from django.contrib import admin
from .models import DiseaseDetection, DiseaseTreatment

# Register your models here.


@admin.register(DiseaseTreatment)
class DiseaseTreatmentAdmin(admin.ModelAdmin):
    list_display = ("disease_name", "crop", "category", "severity", "created_at")
    list_filter = ("crop", "category", "severity")
    search_fields = ("disease_name", "crop", "symptoms")
    ordering = ("crop", "disease_name")


@admin.register(DiseaseDetection)
class DiseaseDetectionAdmin(admin.ModelAdmin):
    list_display = ("disease_name", "farmer_email", "confidence_level", "date_detected")
    list_filter = ("disease_name",)
    search_fields = ("disease_name", "farmer_email")
    ordering = ("-date_detected",)
