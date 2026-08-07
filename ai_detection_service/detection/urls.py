from django.urls import path
from . import views
urlpatterns= [
    path("detect/",views.disease_detect,name="detect_disease"),
    path("generate-report/",views.generate_pdf_report,name="generate_pdf_report"),
    # Our own disease -> treatment/prevention knowledge base (see
    # detection/models.py::DiseaseTreatment), independent of Plant.id.
    path("treatments/",views.list_treatments,name="list_treatments"),
    path("treatments/<str:disease_name>/",views.get_treatment,name="get_treatment"),
    # The authenticated farmer's own past detections, incl. lat/lng ("Day 6"
    # - field intelligence, consumed by the mobile field-detail screen).
    path("detections/",views.list_detections,name="list_detections"),
    path("detections/<int:detection_id>/",views.get_detection_detail,name="get_detection_detail"),
]