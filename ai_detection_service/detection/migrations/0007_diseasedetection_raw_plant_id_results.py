# Generated manually to match the existing migration style in this app
# (see 0006's precedent) - adds a nullable JSONField to persist the full
# original detection response (Plant.id or locally-synthesized), so
# get_detection_detail() can replay it verbatim instead of re-synthesizing
# a lossy flattened version that dropped similar-disease suggestions, real
# treatment lists, and real is_plant/is_healthy data. Nullable because
# existing rows predate this and have no raw response to backfill.

from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('detection', '0006_diseasedetection_latitude_longitude'),
    ]

    operations = [
        migrations.AddField(
            model_name='diseasedetection',
            name='raw_plant_id_results',
            field=models.JSONField(blank=True, null=True),
        ),
    ]
