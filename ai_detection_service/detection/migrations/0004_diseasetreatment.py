# Generated manually to match the existing migration style in this app
# (0001/0003) - adds the DiseaseTreatment knowledge-base table described in
# detection/models.py. Seed data is loaded separately in
# 0005_seed_disease_treatments.py.

from django.db import migrations, models


class Migration(migrations.Migration):

    dependencies = [
        ('detection', '0003_diseasedetection_description'),
    ]

    operations = [
        migrations.CreateModel(
            name='DiseaseTreatment',
            fields=[
                ('id', models.BigAutoField(auto_created=True, primary_key=True, serialize=False, verbose_name='ID')),
                ('disease_name', models.CharField(max_length=255, unique=True)),
                ('crop', models.CharField(max_length=100)),
                ('category', models.CharField(choices=[('fungal', 'Fungal'), ('bacterial', 'Bacterial'), ('viral', 'Viral'), ('oomycete', 'Oomycete'), ('pest', 'Pest')], default='fungal', max_length=20)),
                ('severity', models.CharField(choices=[('mild', 'Mild'), ('moderate', 'Moderate'), ('severe', 'Severe')], default='moderate', max_length=20)),
                ('symptoms', models.TextField()),
                ('treatment', models.TextField()),
                ('prevention', models.TextField()),
                ('created_at', models.DateTimeField(auto_now_add=True)),
            ],
        ),
    ]
