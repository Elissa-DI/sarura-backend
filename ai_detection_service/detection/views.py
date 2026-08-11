import os
import requests
from django.views.decorators.csrf import csrf_exempt
from django.http import JsonResponse, HttpResponse, FileResponse
import base64
import json
import difflib
from confluent_kafka import Producer
from .models import DiseaseDetection, DiseaseTreatment
from . import local_model
import io
from reportlab.pdfgen import canvas
from reportlab.lib.pagesizes import letter
from django.conf import settings
import jwt
from datetime import datetime, timedelta
from django.utils import timezone
import pytz

PLANT_ID_API_URL = "https://plant.id/api/v3/health_assessment?details=local_name,description,url,treatment,classification,common_names,cause"
PLANT_ID_API_KEY = settings.PLANT_ID_API_KEY

#  Use environment variables with fallback to localhost for local development
KAFKA_NOTIFICATION_URL = os.getenv("KAFKA_NOTIFICATION_URL", "http://localhost:8833/api/v1/notifications")
KAFKA_BROKER = os.getenv("KAFKA_BROKER", "localhost:29092") 
KAFKA_TOPIC = "disease-detected"
USER_MANAGEMENT_API_URL = os.getenv("USER_MANAGEMENT_API_URL", "http://localhost:8822/api/v1/user/me")

# Initialize Kafka Producer
producer = Producer({'bootstrap.servers': KAFKA_BROKER})

def get_farmer_email_from_token(request):
    token = request.headers.get("Authorization")
    if not token:
        return JsonResponse({"error": "Token is missing"}, status=400)

    if token.startswith("Bearer "):
        token = token[7:]

    try:
        response = requests.get(
            USER_MANAGEMENT_API_URL,
            headers={"Authorization": f"Bearer {token}"},
            timeout=5  
        )

        if response.status_code == 200:
            user_data = response.json()
            farmer_email = user_data.get("data", {}).get("email")  
            
            if not farmer_email:
                return JsonResponse({"error": "Farmer email not found in response"}, status=400)

            return farmer_email  

        elif response.status_code == 401:
            return JsonResponse({"error": "Invalid or expired token"}, status=401)

        return JsonResponse({"error": "Failed to fetch user data"}, status=500)

    except requests.exceptions.RequestException as e:
        return JsonResponse({"error": f"Auth service unavailable: {str(e)}"}, status=500)


# --- Local disease treatment/prevention knowledge base ------------------
# Own data (see DiseaseTreatment in models.py), independent of Plant.id, so
# treatment advice doesn't depend entirely on a paid third-party API.

def _serialize_treatment(t):
    return {
        "id": t.id,
        "disease_name": t.disease_name,
        "crop": t.crop,
        "category": t.category,
        "severity": t.severity,
        "symptoms": t.symptoms,
        "treatment": t.treatment,
        "prevention": t.prevention,
    }


def _match_disease_treatment(raw_name):
    """Case-insensitive, best-effort match of an external disease name
    (e.g. Plant.id's `disease_name`, which won't line up exactly with our
    own naming) against DiseaseTreatment. Tries exact, then substring, then
    fuzzy (difflib) matching. Returns None - never raises - if nothing
    reasonable is found, so callers can degrade gracefully."""
    if not raw_name or raw_name.strip().lower() == "unknown disease":
        return None

    name = raw_name.strip().lower()
    treatments = list(DiseaseTreatment.objects.all())
    if not treatments:
        return None

    for t in treatments:
        if t.disease_name.lower() == name:
            return t

    for t in treatments:
        tname = t.disease_name.lower()
        if tname in name or name in tname:
            return t

    by_name = {t.disease_name.lower(): t for t in treatments}
    close = difflib.get_close_matches(name, by_name.keys(), n=1, cutoff=0.55)
    return by_name[close[0]] if close else None


def list_treatments(request):
    if request.method != "GET":
        return JsonResponse({"error": "Method not allowed"}, status=405)

    treatments = DiseaseTreatment.objects.all()
    crop = request.GET.get("crop")
    if crop:
        treatments = treatments.filter(crop__iexact=crop)

    return JsonResponse(
        {"results": [_serialize_treatment(t) for t in treatments.order_by("crop", "disease_name")]},
        status=200,
    )


def get_treatment(request, disease_name):
    if request.method != "GET":
        return JsonResponse({"error": "Method not allowed"}, status=405)

    match = _match_disease_treatment(disease_name)
    if not match:
        return JsonResponse({"error": "No treatment info found for this disease"}, status=404)

    return JsonResponse(_serialize_treatment(match), status=200)

# --------------------------------------------------------------------------


# --- Local model integration ("Day 5") ------------------------------------
# See settings.USE_LOCAL_MODEL for the default-off rationale and
# detection/local_model.py for the model contract itself.

def _synthesize_plant_id_results(label, confidence, description, image_url, treatment=None):
    """Wrap a local-model prediction into the same nested shape Plant.id's
    /health_assessment response uses (`result.disease.suggestions[...]`),
    so everything downstream of this point in disease_detect() - the
    DiseaseDetection row, the Kafka payload, and critically the mobile
    app's response parsing (app/(modals)/diagnosis/index.tsx and
    treatment.tsx in sarura-mobile-app, which read this shape directly) -
    doesn't need to know or care whether Plant.id or the local model
    produced the result.

    IMPORTANT: the mobile app dereferences several of these fields WITHOUT
    optional chaining (`.input.images[0]`, `.details.classification.map`,
    `.details.treatment.biological.map`, `.details.treatment.prevention.map`,
    and - as of the diagnosis screen's 2026-08 redesign -
    `.result.is_healthy.binary` / `.result.is_plant.probability` too -
    verified against sarura-mobile-app/app/(modals)/diagnosis/index.tsx
    and treatment.tsx), so they must always be present as the right type
    (arrays, even if empty) or those screens will crash on the local-model
    AND historical-detection paths (get_detection_detail() below calls this
    for every past detection, regardless of whether it originally came from
    Plant.id or the local model - DiseaseDetection only persists the
    flattened disease_name/confidence_level/description, never Plant.id's
    original is_healthy/is_plant blocks, so there is no real value to
    recover here even for a detection that originally went through
    Plant.id). `is_plant`/`is_healthy` below are therefore reasonable
    synthesized defaults, not real model output: this function only ever
    runs when a disease label was already identified, so `is_plant` is
    always true (the image was already treated as plant matter) and
    `is_healthy` is always false (there is, by definition, a diagnosed
    disease) - `is_healthy.probability` uses `1 - confidence` as a rough
    inverse proxy so it at least moves in a sensible direction. `treatment`
    is our own DiseaseTreatment match (see _match_disease_treatment) if one
    was found - its long-form treatment/prevention text gets wrapped as a
    single-item list to fill Plant.id's per-item "biological"/"prevention"
    list shape."""
    biological = [treatment.treatment] if treatment else []
    prevention = [treatment.prevention] if treatment else []

    return {
        "input": {
            "images": [image_url],
        },
        "result": {
            "is_plant": {
                "probability": 1.0,
                "threshold": 0.5,
                "binary": True,
            },
            "is_healthy": {
                "probability": max(0.0, 1.0 - confidence),
                "threshold": 0.5,
                "binary": False,
            },
            "disease": {
                "suggestions": [
                    {
                        "id": "local-model",
                        "name": label,
                        "probability": confidence,
                        "details": {
                            "local_name": label,
                            "description": description,
                            "url": "",
                            "treatment": {
                                "biological": biological,
                                "prevention": prevention,
                                "chemical": [],
                            },
                            "classification": [],
                            "common_names": None,
                            "cause": None,
                            "language": "en",
                            "entity_id": "local-model",
                        },
                    }
                ]
            }
        },
        "source": "local_model",
    }


def _run_local_model_detection(image_data, image_url):
    """Try the local model on the already-downloaded image bytes. Returns a
    Plant.id-shaped results dict on success, or None if the local model is
    disabled, unavailable, or fails - callers should fall back to Plant.id
    on None, never treat it as a hard error."""
    prediction = local_model.predict(image_data)
    if not prediction:
        return None

    label = prediction["label"]
    confidence = prediction["confidence"]

    # Nice-to-have synergy with the Day 3 treatment KB: use our own
    # treatment text as the description (and biological/prevention lists
    # above) when the local model has no descriptive text of its own
    # (unlike Plant.id, which returns one).
    matched_treatment = _match_disease_treatment(label)
    if matched_treatment:
        description = matched_treatment.treatment
    else:
        description = (
            f"Detected locally as '{label}' (local model, PlantDoc taxonomy). "
            f"No matching entry in the local treatment knowledge base yet."
        )

    return _synthesize_plant_id_results(label, confidence, description, image_url, matched_treatment)

# --------------------------------------------------------------------------


@csrf_exempt
def disease_detect(request):
    
    
    if request.method == "POST":
        try:
            data = json.loads(request.body.decode("utf-8"))
            print(f"Received data: {data}")
            image_url = data.get("image_url")
            # GPS location captured on the mobile client at detect time
            # ("Day 6" - field intelligence). Optional: absent/None is fine,
            # this never blocks or errors the detection itself.
            latitude = data.get("latitude")
            longitude = data.get("longitude")

            if not image_url:
                return JsonResponse({'error': "No image URL provided"}, status=400)

            # Download the image
            response = requests.get(image_url)
            if response.status_code != 200:
                return JsonResponse({'error': "Failed to download image"}, status=400)

            image_data = response.content
            img_base64 = base64.b64encode(image_data).decode('utf-8')

            plant_results = None

            # --- Prediction source selection ("Day 5") -------------------
            # USE_LOCAL_MODEL defaults to False (see settings.py for the
            # full rationale: 41.5% measured accuracy, taxonomy mismatch
            # with Plant.id). When it's on, try the local model first and
            # fall through to Plant.id below if it's unavailable or fails
            # for any reason - the local path never blocks or errors the
            # request, it just declines to produce a result.
            if settings.USE_LOCAL_MODEL:
                plant_results = _run_local_model_detection(image_data, image_url)
                if plant_results is None:
                    print("Local model unavailable/failed - falling back to Plant.id API")
            # --- end prediction source selection --------------------------

            if plant_results is None:
                # Call Plant ID API (primary/default source)
                payload = {
                    "images": [img_base64]
                }

                plant_api_response = requests.post(
                    PLANT_ID_API_URL,
                    headers={"Content-Type": "application/json", "Api-Key": PLANT_ID_API_KEY},
                    data=json.dumps(payload)
                )

                print(f"Plant ID API Response Code: {plant_api_response.status_code}")
                print(f"Plant ID API Response: {plant_api_response.text}")

                if plant_api_response.status_code == 201:
                    plant_results = plant_api_response.json()
                else:
                    return JsonResponse({'error': "Failed to process image with Plant ID API"}, status=400)

            disease_suggestions = plant_results.get("result", {}).get("disease", {}).get("suggestions", [])

            if disease_suggestions:
                disease_name = disease_suggestions[0].get("name", "Unknown Disease")
                confidence_score = disease_suggestions[0].get("probability", 0)
                description = disease_suggestions[0].get("details", {}).get("description", "")
            else:
                disease_name = "Unknown Disease"
                confidence_score = 0
                description = ""

            farmer_email = get_farmer_email_from_token(request)
            if isinstance(farmer_email, JsonResponse):
                return farmer_email

            # Create a new disease detection record. `raw_plant_id_results`
            # persists the FULL response (real Plant.id JSON, or the local
            # model's synthesized equivalent) - not just the flattened
            # name/confidence/description above - so get_detection_detail()
            # can later replay the real similar-disease suggestions, real
            # treatment lists, and real is_plant/is_healthy blocks instead
            # of re-synthesizing a lossy stand-in.
            detection = DiseaseDetection.objects.create(
                farmer_email=farmer_email,
                image_url=image_url,
                disease_name=disease_name,
                confidence_level=confidence_score,
                description=description,
                latitude=latitude,
                longitude=longitude,
                raw_plant_id_results=plant_results,
            )

            # Publish to Kafka - include farmer_email so notification-service can
            # address the resulting alert to this farmer instead of broadcasting it,
            # and detection_id (added 2026-08-11) so the saved Notification can
            # carry a real reference back to this scan - lets the mobile app deep-link
            # a tapped ALERT straight to GET /ai/detections/<id>/ instead of just
            # showing static text with no way to open the actual result.
            kafka_payload = {**plant_results, "farmer_email": farmer_email, "detection_id": detection.id}
            producer.produce(KAFKA_TOPIC, json.dumps(kafka_payload).encode("utf-8"))
            producer.flush()
            print(f"Published to Kafka: {json.dumps(kafka_payload)}")

            # --- Local treatment KB lookup (added 2026-08-06, keep small/localized) ---
            sarura_treatment_info = None
            matched_treatment = _match_disease_treatment(disease_name)
            if matched_treatment:
                sarura_treatment_info = _serialize_treatment(matched_treatment)
            # --- end local treatment KB lookup ---

            return JsonResponse(
                {"plant_id_results": plant_results, "sarura_treatment_info": sarura_treatment_info},
                status=200,
            )
            
        except Exception as e:
            return JsonResponse({'error': f"Internal Server Error: {str(e)}"}, status=500)


@csrf_exempt
def generate_pdf_report(request):
    farmer_email = get_farmer_email_from_token(request)
    
    # Handle if token is invalid
    if isinstance(farmer_email, JsonResponse):
        return farmer_email

    start_date_str = request.GET.get("start_date")
    end_date_str = request.GET.get("end_date")

    if not start_date_str or not end_date_str:
        return JsonResponse({'error': 'Start and end dates are required'}, status=400)

    try:
        local_tz = pytz.timezone("Africa/Kigali")
        start_date = local_tz.localize(datetime.strptime(start_date_str, "%Y-%m-%d"))
        end_date = local_tz.localize(datetime.strptime(end_date_str, "%Y-%m-%d") + timedelta(days=1))
    except ValueError:
        return JsonResponse({'error': 'Invalid date format. Use YYYY-MM-DD.'}, status=400)

    detections = DiseaseDetection.objects.filter(
        farmer_email=farmer_email,
        date_detected__range=(start_date, end_date)
    )

    print(f"Farmer email: {farmer_email}")
    print(f"Start: {start_date}, End: {end_date}")
    print(f"Detections count: {detections.count()}")

    downloads_dir = os.path.join(settings.MEDIA_ROOT, "downloads")
    os.makedirs(downloads_dir, exist_ok=True)

    start_str = start_date.strftime('%Y_%m_%d')
    end_str = (end_date - timedelta(days=1)).strftime('%Y_%m_%d')
    pdf_filename = f"disease_report_{start_str}_to_{end_str}.pdf"
    pdf_path = os.path.join(downloads_dir, pdf_filename)

    # Create PDF
    buffer = io.BytesIO()
    p = canvas.Canvas(buffer, pagesize=letter)
    p.drawString(100, 750, "Disease Detection Report")

    y = 730
    for detection in detections:
        line = f"{detection.disease_name} on {detection.date_detected.strftime('%Y-%m-%d %H:%M:%S')} (confidence: {detection.confidence_level:.2f})"
        p.drawString(100, y, line)
        y -= 20
        p.drawString(100, y, f"Description: {detection.description[:100]}...")
        y -= 40

    p.showPage()
    p.save()

    buffer.seek(0)

    with open(pdf_path, "wb") as f:
        f.write(buffer.getvalue())

    print(f"Saved PDF to: {pdf_path}")

    return FileResponse(buffer, as_attachment=True, filename=pdf_filename)


# --- Detection history ("Day 6" - field intelligence) ----------------------
# Feeds the mobile field-detail screen (app/(modals)/fields/[id].tsx), which
# filters this list client-side to the detections that fall inside a given
# field's boundary via a point-in-polygon check. Auth follows the same
# pattern as disease_detect/generate_pdf_report (forward-the-token via
# get_farmer_email_from_token) - a farmer only ever sees their own history.

def list_detections(request):
    if request.method != "GET":
        return JsonResponse({"error": "Method not allowed"}, status=405)

    farmer_email = get_farmer_email_from_token(request)
    if isinstance(farmer_email, JsonResponse):
        return farmer_email

    detections = DiseaseDetection.objects.filter(farmer_email=farmer_email).order_by("-date_detected")

    # Deliberately includes rows with null latitude/longitude (pre-Day-6
    # rows, or ones captured with location permission denied) rather than
    # skipping them - callers that care about location (like the field
    # detail screen's point-in-polygon filter) can filter nulls out
    # themselves, but a farmer's full detection history shouldn't silently
    # drop entries just because they lack GPS data.
    results = [
        {
            "id": d.id,
            "disease_name": d.disease_name,
            "confidence_level": d.confidence_level,
            "date_detected": d.date_detected.isoformat(),
            "latitude": d.latitude,
            "longitude": d.longitude,
            "image_url": d.image_url,
        }
        for d in detections
    ]

    return JsonResponse({"results": results}, status=200)


def get_detection_detail(request, detection_id):
    """A single past detection, in the exact same
    {plant_id_results, sarura_treatment_info} shape disease_detect() returns
    - lets the mobile results screen render a historical scan (tapped from
    Recent Scans / History / a field's detection map) with zero changes to
    its existing parsing logic.

    Prefers the REAL response captured at detect time
    (detection.raw_plant_id_results - added 2026-08-11) over re-synthesizing
    one: only that raw response has the full similar-disease suggestions,
    real treatment.biological/prevention/chemical lists, and real
    is_plant/is_healthy blocks. Falls back to
    _synthesize_plant_id_results() (same trick disease_detect() uses for the
    local-model path) only for rows created before that field existed -
    those genuinely have nothing more than the flattened
    name/confidence/description to work with, so a historical view of one
    will still show empty similar-diseases/treatment lists and a synthesized
    is_plant/is_healthy, unlike detections made after this fix."""
    if request.method != "GET":
        return JsonResponse({"error": "Method not allowed"}, status=405)

    farmer_email = get_farmer_email_from_token(request)
    if isinstance(farmer_email, JsonResponse):
        return farmer_email

    try:
        # Scoped to the caller's own email so one farmer can't view another's
        # detection by guessing an id - same "not found" either way, no
        # existence leak.
        detection = DiseaseDetection.objects.get(id=detection_id, farmer_email=farmer_email)
    except DiseaseDetection.DoesNotExist:
        return JsonResponse({"error": "Detection not found"}, status=404)

    matched_treatment = _match_disease_treatment(detection.disease_name)
    if detection.raw_plant_id_results:
        plant_id_results = detection.raw_plant_id_results
    else:
        plant_id_results = _synthesize_plant_id_results(
            detection.disease_name,
            detection.confidence_level,
            detection.description or "",
            detection.image_url,
            matched_treatment,
        )
    sarura_treatment_info = _serialize_treatment(matched_treatment) if matched_treatment else None

    return JsonResponse(
        {"plant_id_results": plant_id_results, "sarura_treatment_info": sarura_treatment_info},
        status=200,
    )
