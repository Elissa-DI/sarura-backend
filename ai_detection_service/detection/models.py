from django.db import models

# Create your models here.


class DiseaseDetection(models.Model):
    farmer_email= models.CharField(max_length=255)
    image_url = models.URLField()
    disease_name=models.CharField(max_length=255)
    confidence_level= models.FloatField()
    date_detected= models.DateTimeField(auto_now_add=True)
    description= models.TextField()
    # GPS location captured on the mobile client at detect time ("Day 6" -
    # field intelligence: lets a farmer's mapped Field, see activities-service,
    # show which past detections fell inside its boundary). Nullable since
    # existing rows predate this and location is best-effort (mobile proceeds
    # without it if permission is denied/unavailable).
    latitude = models.FloatField(null=True, blank=True)
    longitude = models.FloatField(null=True, blank=True)
    # The full result dict disease_detect() got back (real Plant.id JSON,
    # or a locally-synthesized equivalent - see _synthesize_plant_id_results
    # in views.py), not just the flattened name/confidence/description
    # above. Added 2026-08-11: get_detection_detail() used to have no way
    # to recover a past detection's OTHER suggestions (similar diseases),
    # its real treatment.biological/prevention/chemical lists, or its real
    # is_plant/is_healthy blocks - those fields simply weren't persisted
    # anywhere, so viewing a historical scan always showed "no similar
    # diseases", empty treatment lists, and a fabricated 100% plant-match.
    # Nullable/blank because rows created before this field existed have
    # no raw response to fall back on - get_detection_detail() still
    # synthesizes a (lossy) equivalent for those old rows.
    raw_plant_id_results = models.JSONField(null=True, blank=True)

    def __str__(self):
        return self.disease_name


class DiseaseTreatment(models.Model):
    """Our own disease -> treatment/prevention knowledge base, so treatment
    advice doesn't depend entirely on the paid Plant.id API. Looked up
    (case-insensitive, fuzzy) by disease name from disease_detect() in
    views.py, and exposed directly via the treatments/ read endpoints for
    the mobile app."""

    CATEGORY_CHOICES = [
        ("fungal", "Fungal"),
        ("bacterial", "Bacterial"),
        ("viral", "Viral"),
        ("oomycete", "Oomycete"),
        ("pest", "Pest"),
    ]

    SEVERITY_CHOICES = [
        ("mild", "Mild"),
        ("moderate", "Moderate"),
        ("severe", "Severe"),
    ]

    disease_name = models.CharField(max_length=255, unique=True)
    crop = models.CharField(max_length=100)
    category = models.CharField(max_length=20, choices=CATEGORY_CHOICES, default="fungal")
    severity = models.CharField(max_length=20, choices=SEVERITY_CHOICES, default="moderate")
    symptoms = models.TextField()
    treatment = models.TextField()
    prevention = models.TextField()
    created_at = models.DateTimeField(auto_now_add=True)

    def __str__(self):
        return f"{self.disease_name} ({self.crop})"