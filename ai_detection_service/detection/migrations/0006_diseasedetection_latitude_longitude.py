# Generated manually to match the existing migration style in this app
# (see 0004's precedent) - adds nullable latitude/longitude to
# DiseaseDetection ("Day 6": GPS-tagged detections for field intelligence).
# Nullable because existing rows predate this and mobile capture is
# best-effort (proceeds without coordinates if location is unavailable).

from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('detection', '0005_seed_disease_treatments'),
    ]

    operations = [
        migrations.AddField(
            model_name='diseasedetection',
            name='latitude',
            field=models.FloatField(blank=True, null=True),
        ),
        migrations.AddField(
            model_name='diseasedetection',
            name='longitude',
            field=models.FloatField(blank=True, null=True),
        ),
    ]
