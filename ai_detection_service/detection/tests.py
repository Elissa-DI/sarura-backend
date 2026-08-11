"""Real tests for the two riskiest pieces of detection/views.py touched this
session (see sarura-backend/CLAUDE.md's "Recent changes" for the bugs these
guard against):

1. `_synthesize_plant_id_results()` - wraps a local-model prediction (or a
   historical detection with no `raw_plant_id_results`) into the exact
   nested shape the mobile app's diagnosis screens dereference WITHOUT
   optional chaining. A real, previously-shipped bug had `is_healthy`/
   `is_plant` missing from this output entirely, which crashed the mobile
   app the moment those screens started reading those two fields.

2. `get_detection_detail()` - must return `detection.raw_plant_id_results`
   verbatim when present (real Plant.id/local-model data captured at detect
   time), and only fall back to `_synthesize_plant_id_results()` for older
   rows that predate that field. Getting this branch backwards was the
   exact bug that made every historical scan show "no similar diseases"
   and fabricated data.

Uses Django's built-in `SimpleTestCase` (no real database - the app's
default DATABASES points at the docker-compose Postgres instance, which
these tests must not touch) with `DiseaseDetection`/`DiseaseTreatment`
faked via `unittest.mock`/`types.SimpleNamespace` rather than hitting a real
DB. Run via:
    manage.py test detection --settings=ai_detection_service.test_settings
(test_settings.py swaps in an isolated in-memory SQLite database purely so
`manage.py test`'s own test-database bootstrapping - which runs
unconditionally regardless of whether any given test needs the DB - has
somewhere harmless to point; none of the tests below actually touch it).
"""
import json
from types import SimpleNamespace
from unittest.mock import patch

from django.http import JsonResponse
from django.test import RequestFactory, SimpleTestCase

from detection import views
from detection.models import DiseaseDetection


class SynthesizePlantIdResultsTests(SimpleTestCase):
    """`_synthesize_plant_id_results()` must always produce every field the
    mobile app dereferences without optional chaining, per the function's
    own docstring: `input.images[0]`, `result.is_plant.probability`/
    `.binary`, `result.is_healthy.probability`/`.binary`,
    `details.classification` (array), `details.treatment.biological`/
    `.prevention` (arrays)."""

    def _assert_full_shape_present(self, payload, expected_label, expected_confidence, expected_image_url):
        self.assertEqual(payload["input"]["images"], [expected_image_url])

        is_plant = payload["result"]["is_plant"]
        self.assertIs(is_plant["binary"], True)
        self.assertEqual(is_plant["probability"], 1.0)

        # The real bug this session found: is_plant/is_healthy were missing
        # from this dict entirely. Assert both are present with the right
        # (synthesized-default) values, not just "some" is_healthy/is_plant
        # dereferenced later without checking presence.
        is_healthy = payload["result"]["is_healthy"]
        self.assertIs(is_healthy["binary"], False)
        self.assertEqual(is_healthy["probability"], max(0.0, 1.0 - expected_confidence))

        suggestion = payload["result"]["disease"]["suggestions"][0]
        self.assertEqual(suggestion["name"], expected_label)
        self.assertEqual(suggestion["probability"], expected_confidence)

        details = suggestion["details"]
        self.assertIsInstance(details["classification"], list)
        self.assertIsInstance(details["treatment"]["biological"], list)
        self.assertIsInstance(details["treatment"]["prevention"], list)
        self.assertIsInstance(details["treatment"]["chemical"], list)

        self.assertEqual(payload["source"], "local_model")

    def test_no_kb_match_treatment_is_none_still_produces_full_shape(self):
        payload = views._synthesize_plant_id_results(
            label="Late Blight",
            confidence=0.73,
            description="Detected locally as 'Late Blight'.",
            image_url="https://example.com/img.jpg",
            treatment=None,
        )

        self._assert_full_shape_present(payload, "Late Blight", 0.73, "https://example.com/img.jpg")

        # No KB match -> empty (not missing/None) biological/prevention lists.
        details = payload["result"]["disease"]["suggestions"][0]["details"]
        self.assertEqual(details["treatment"]["biological"], [])
        self.assertEqual(details["treatment"]["prevention"], [])

    def test_kb_match_found_wraps_treatment_and_prevention_text_as_single_item_lists(self):
        fake_treatment = SimpleNamespace(
            treatment="Apply copper-based fungicide weekly.",
            prevention="Rotate crops and avoid overhead irrigation.",
        )

        payload = views._synthesize_plant_id_results(
            label="Late Blight",
            confidence=0.9,
            description="Apply copper-based fungicide weekly.",
            image_url="https://example.com/img2.jpg",
            treatment=fake_treatment,
        )

        self._assert_full_shape_present(payload, "Late Blight", 0.9, "https://example.com/img2.jpg")

        details = payload["result"]["disease"]["suggestions"][0]["details"]
        self.assertEqual(details["treatment"]["biological"], ["Apply copper-based fungicide weekly."])
        self.assertEqual(details["treatment"]["prevention"], ["Rotate crops and avoid overhead irrigation."])

    def test_is_healthy_probability_never_goes_negative_at_full_confidence(self):
        payload = views._synthesize_plant_id_results(
            label="Some Disease", confidence=1.0, description="", image_url="https://example.com/x.jpg", treatment=None,
        )
        self.assertEqual(payload["result"]["is_healthy"]["probability"], 0.0)


class GetDetectionDetailTests(SimpleTestCase):
    """`get_detection_detail()` - the branch that decides whether a
    historical scan replays its real captured `raw_plant_id_results` or
    re-synthesizes a lossy stand-in. Fully mocked ORM/auth so no real
    database is ever touched."""

    def setUp(self):
        self.factory = RequestFactory()

    def _make_fake_detection(self, raw_plant_id_results):
        return SimpleNamespace(
            id=42,
            disease_name="Late Blight",
            confidence_level=0.85,
            description="Some description",
            image_url="https://example.com/scan.jpg",
            farmer_email="farmer@example.com",
            raw_plant_id_results=raw_plant_id_results,
        )

    def test_wrong_method_returns_405(self):
        request = self.factory.post("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)
        self.assertEqual(response.status_code, 405)

    @patch("detection.views.get_farmer_email_from_token")
    def test_auth_failure_is_returned_directly(self, mock_get_email):
        auth_error = JsonResponse({"error": "Invalid or expired token"}, status=401)
        mock_get_email.return_value = auth_error

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        self.assertIs(response, auth_error)
        self.assertEqual(response.status_code, 401)

    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_unknown_detection_id_returns_404(self, mock_get, mock_get_email):
        mock_get_email.return_value = "farmer@example.com"
        mock_get.side_effect = DiseaseDetection.DoesNotExist()

        request = self.factory.get("/ai/detections/999/")
        response = views.get_detection_detail(request, 999)

        self.assertEqual(response.status_code, 404)
        self.assertEqual(json.loads(response.content), {"error": "Detection not found"})

    @patch("detection.views._match_disease_treatment")
    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_raw_plant_id_results_present_is_returned_verbatim_not_resynthesized(
        self, mock_get, mock_get_email, mock_match
    ):
        real_captured_response = {
            "result": {
                "is_plant": {"probability": 0.42, "binary": True},
                "disease": {"suggestions": [{"name": "Real Similar Disease A"}, {"name": "Real Similar Disease B"}]},
            },
            "source": "plant_id",  # tell-tale that this came from the real captured payload, not a synthesis
        }
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results=real_captured_response)
        mock_get_email.return_value = "farmer@example.com"
        mock_match.return_value = None

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        body = json.loads(response.content)
        self.assertEqual(response.status_code, 200)
        # Verbatim - the exact captured dict, not a re-synthesized one (a
        # synthesized payload would have source == "local_model" and a
        # single-suggestion list, per _synthesize_plant_id_results).
        self.assertEqual(body["plant_id_results"], real_captured_response)
        self.assertEqual(
            len(body["plant_id_results"]["result"]["disease"]["suggestions"]), 2,
            "the real multi-suggestion list must survive untouched",
        )

    @patch("detection.views._match_disease_treatment")
    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_missing_raw_plant_id_results_falls_back_to_synthesis(self, mock_get, mock_get_email, mock_match):
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results=None)
        mock_get_email.return_value = "farmer@example.com"
        mock_match.return_value = None

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        body = json.loads(response.content)
        self.assertEqual(response.status_code, 200)
        # Synthesized shape - source == "local_model" is the tell (see
        # _synthesize_plant_id_results), and it must still carry the full
        # is_plant/is_healthy shape even on this fallback path.
        self.assertEqual(body["plant_id_results"]["source"], "local_model")
        self.assertIn("is_healthy", body["plant_id_results"]["result"])
        self.assertIn("is_plant", body["plant_id_results"]["result"])
        self.assertEqual(
            body["plant_id_results"]["result"]["disease"]["suggestions"][0]["name"], "Late Blight",
        )

    @patch("detection.views._match_disease_treatment")
    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_empty_dict_raw_plant_id_results_is_falsy_and_also_falls_back_to_synthesis(
        self, mock_get, mock_get_email, mock_match
    ):
        # raw_plant_id_results={} is a legal JSONField value distinct from
        # None - the view's `if detection.raw_plant_id_results:` check is a
        # truthiness check, so an empty dict must take the same fallback
        # branch as a genuinely absent value, not be treated as "present".
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results={})
        mock_get_email.return_value = "farmer@example.com"
        mock_match.return_value = None

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        body = json.loads(response.content)
        self.assertEqual(body["plant_id_results"]["source"], "local_model")

    @patch("detection.views._match_disease_treatment")
    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_sarura_treatment_info_included_when_a_kb_match_is_found(self, mock_get, mock_get_email, mock_match):
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results={"source": "plant_id", "result": {}})
        mock_get_email.return_value = "farmer@example.com"
        mock_match.return_value = SimpleNamespace(
            id=7, disease_name="Late Blight", crop="Potato", category="oomycete",
            severity="severe", symptoms="...", treatment="...", prevention="...",
        )

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        body = json.loads(response.content)
        self.assertIsNotNone(body["sarura_treatment_info"])
        self.assertEqual(body["sarura_treatment_info"]["disease_name"], "Late Blight")

    @patch("detection.views._match_disease_treatment")
    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_sarura_treatment_info_is_none_when_no_kb_match(self, mock_get, mock_get_email, mock_match):
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results={"source": "plant_id", "result": {}})
        mock_get_email.return_value = "farmer@example.com"
        mock_match.return_value = None

        request = self.factory.get("/ai/detections/42/")
        response = views.get_detection_detail(request, 42)

        body = json.loads(response.content)
        self.assertIsNone(body["sarura_treatment_info"])

    @patch("detection.views.get_farmer_email_from_token")
    @patch("detection.views.DiseaseDetection.objects.get")
    def test_lookup_is_scoped_to_the_requesting_farmers_own_email(self, mock_get, mock_get_email):
        # get_detection_detail() queries
        # DiseaseDetection.objects.get(id=..., farmer_email=...) - one
        # farmer can't view another's detection by guessing an id. Assert
        # the resolved email is actually passed into the lookup, not just
        # the id.
        mock_get_email.return_value = "farmer@example.com"
        mock_get.return_value = self._make_fake_detection(raw_plant_id_results={"source": "plant_id", "result": {}})

        request = self.factory.get("/ai/detections/42/")
        with patch("detection.views._match_disease_treatment", return_value=None):
            views.get_detection_detail(request, 42)

        mock_get.assert_called_once_with(id=42, farmer_email="farmer@example.com")
