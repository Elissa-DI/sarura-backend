# Data migration: seeds the DiseaseTreatment knowledge base with real,
# agronomically-accurate content (not placeholder text) so treatment advice
# no longer depends entirely on the paid Plant.id API. Covers PlantVillage's
# 38-class vocabulary (apple, corn/maize, grape, potato, tomato - see
# Plant-Detection-Model/streamlit-app/app/class_indices.json) plus crops
# specific to this platform's actual market, Rwanda (cassava, banana,
# coffee, beans).
#
# Idiomatic Django data migration (RunPython) rather than a management
# command, so the seed data ships automatically with `migrate` the same way
# the schema does - no separate manual step to remember.

from django.db import migrations

DISEASE_TREATMENTS = [
    {
        "disease_name": "Apple Scab",
        "crop": "Apple",
        "category": "fungal",
        "severity": "moderate",
        "symptoms": (
            "Olive-green to black velvety spots on leaves and fruit; "
            "leaves may pucker, curl, and drop early; fruit develops dark, "
            "scabby, corky lesions and can crack."
        ),
        "treatment": (
            "Remove and destroy fallen leaves and infected fruit to reduce "
            "overwintering spores. Apply a protectant fungicide (e.g. "
            "captan or a copper-based fungicide) starting at green tip and "
            "continuing on a 7-10 day schedule through wet spring weather; "
            "myclobutanil or other DMI fungicides can be used curatively on "
            "light infections."
        ),
        "prevention": (
            "Plant scab-resistant apple varieties where possible. Prune to "
            "open the canopy for better air circulation and faster leaf "
            "drying. Rake and destroy fallen leaves each autumn. Avoid "
            "overhead irrigation that keeps foliage wet."
        ),
    },
    {
        "disease_name": "Apple Black Rot",
        "crop": "Apple",
        "category": "fungal",
        "severity": "moderate",
        "symptoms": (
            "Purple-bordered leaf spots (\"frogeye leaf spot\"), sunken "
            "brown-to-black concentric rings on fruit that eventually "
            "mummify, and reddish-brown to black cankers on limbs and "
            "trunk."
        ),
        "treatment": (
            "Prune out and destroy cankered wood and mummified fruit, "
            "cutting well below visible infection. Apply fungicides "
            "(captan, thiophanate-methyl, or copper) from bloom through "
            "summer - the same spray program used for apple scab usually "
            "controls both."
        ),
        "prevention": (
            "Remove dead or weakened wood and mummified fruit promptly, "
            "since the fungus survives in this debris. Avoid tree stress "
            "(irrigate in dry spells, avoid mechanical wounds) as stressed "
            "trees are far more susceptible. Maintain good orchard-floor "
            "sanitation."
        ),
    },
    {
        "disease_name": "Cedar Apple Rust",
        "crop": "Apple",
        "category": "fungal",
        "severity": "mild",
        "symptoms": (
            "Bright yellow-orange spots on upper leaf surfaces that "
            "enlarge and develop small black dots; orange, tube-like "
            "structures form on the leaf underside; fruit can show similar "
            "lesions and become deformed. Requires a nearby juniper/cedar "
            "host to complete its life cycle."
        ),
        "treatment": (
            "Apply protectant fungicides (myclobutanil, propiconazole, or "
            "mancozeb) beginning at pink bud stage and continuing through "
            "early cover sprays - once yellow spots appear, that season's "
            "infection cannot be reversed."
        ),
        "prevention": (
            "Remove nearby eastern red cedar/juniper trees within a few "
            "hundred meters where feasible, since the fungus alternates "
            "between apple and juniper hosts. Plant rust-resistant apple "
            "varieties."
        ),
    },
    {
        "disease_name": "Northern Corn Leaf Blight",
        "crop": "Maize",
        "category": "fungal",
        "severity": "severe",
        "symptoms": (
            "Long, elliptical, cigar-shaped gray-green to tan lesions "
            "(2.5-15cm) on lower leaves first, spreading upward; lesions "
            "can merge and blight entire leaves, reducing photosynthesis "
            "and yield."
        ),
        "treatment": (
            "Apply a foliar fungicide (a strobilurin or triazole-"
            "strobilurin premix) if disease appears before or during "
            "tasseling on susceptible hybrids, especially under humid "
            "conditions. Most cost-effective on high-value seed or when "
            "disease pressure is severe."
        ),
        "prevention": (
            "Plant resistant/tolerant maize hybrids where available. "
            "Rotate with a non-host crop (e.g. beans, cassava) for at "
            "least one season, since the fungus survives in maize "
            "residue. Till under or remove crop residue after harvest to "
            "reduce inoculum."
        ),
    },
    {
        "disease_name": "Grape Black Rot",
        "crop": "Grape",
        "category": "fungal",
        "severity": "severe",
        "symptoms": (
            "Small tan spots with dark borders on leaves; berries develop "
            "light brown circular spots that rapidly enlarge, rotting and "
            "shriveling into hard black \"mummies\" covered with tiny "
            "black fruiting bodies."
        ),
        "treatment": (
            "Apply protectant fungicides (mancozeb, myclobutanil, or "
            "captan) starting at 2-5cm shoot growth and continuing through "
            "berry set - infected berries cannot be cured once symptomatic. "
            "Remove and destroy mummified berries and infected canes "
            "during dormant pruning."
        ),
        "prevention": (
            "Prune to open the canopy for airflow and sun penetration, "
            "remove mummified berries from vines and the ground, and "
            "choose less susceptible cultivars where possible."
        ),
    },
    {
        "disease_name": "Potato Early Blight",
        "crop": "Potato",
        "category": "fungal",
        "severity": "moderate",
        "symptoms": (
            "Dark brown to black lesions with concentric \"target-board\" "
            "rings, typically starting on older/lower leaves; lesions may "
            "have a yellow halo; severe infection causes leaf yellowing "
            "and premature defoliation, reducing tuber size."
        ),
        "treatment": (
            "Apply protectant fungicides (chlorothalonil, mancozeb) or "
            "systemic products (azoxystrobin) on a 7-14 day schedule once "
            "lesions appear, especially in warm, humid conditions. Remove "
            "severely infected lower leaves where practical."
        ),
        "prevention": (
            "Rotate potatoes with non-solanaceous crops for 2-3 years. "
            "Ensure adequate soil fertility (especially nitrogen), since "
            "nutrient-stressed plants are more susceptible. Avoid "
            "overhead irrigation late in the day; stake/space plants for "
            "airflow."
        ),
    },
    {
        "disease_name": "Potato Late Blight",
        "crop": "Potato",
        "category": "oomycete",
        "severity": "severe",
        "symptoms": (
            "Water-soaked, pale-to-dark green lesions on leaves that "
            "rapidly turn brown/black, often with a white fuzzy mold ring "
            "on the underside in humid weather; can destroy a field within "
            "days and also rots tubers in storage. The pathogen behind the "
            "historic Irish Potato Famine and still one of the most "
            "destructive potato diseases in East Africa."
        ),
        "treatment": (
            "Apply a systemic/translaminar fungicide (e.g. metalaxyl "
            "combined with mancozeb, or a cymoxanil-based product) "
            "immediately at first sign of infection and repeat every 5-7 "
            "days in wet weather. Remove and destroy infected plants/"
            "foliage - do not compost. In severe outbreaks, destroy "
            "affected plots rather than harvesting, to prevent tuber rot "
            "spreading in storage."
        ),
        "prevention": (
            "Use certified disease-free seed potatoes. Plant resistant "
            "varieties where available. Avoid overhead irrigation and "
            "ensure good field drainage and spacing for airflow. Hill "
            "soil well over tubers, and scout fields frequently during "
            "cool, wet weather when the disease spreads fastest."
        ),
    },
    {
        "disease_name": "Tomato Early Blight",
        "crop": "Tomato",
        "category": "fungal",
        "severity": "moderate",
        "symptoms": (
            "Dark, target-like concentric-ringed spots on older leaves "
            "first, often with yellowing around the lesion; can also "
            "cause dark sunken lesions on stems and leathery dark spots "
            "near the stem end of fruit."
        ),
        "treatment": (
            "Apply chlorothalonil, mancozeb, or copper-based fungicides "
            "at 7-10 day intervals once symptoms appear. Remove and "
            "destroy infected lower leaves to slow spread."
        ),
        "prevention": (
            "Stake or cage plants and mulch to prevent soil splash onto "
            "lower leaves. Rotate with non-solanaceous crops for 2-3 "
            "years. Water at the base rather than overhead, and space "
            "plants for airflow."
        ),
    },
    {
        "disease_name": "Tomato Late Blight",
        "crop": "Tomato",
        "category": "oomycete",
        "severity": "severe",
        "symptoms": (
            "Large, irregular water-soaked greenish-black blotches on "
            "leaves that spread quickly, often with white mold growth on "
            "the underside in humid weather; brown, greasy-looking "
            "lesions on stems; firm brown blotchy rot on fruit. Can wipe "
            "out a planting within a week under cool, wet conditions."
        ),
        "treatment": (
            "Apply protectant/systemic fungicides (mancozeb plus "
            "metalaxyl, or a cymoxanil-based product) immediately at "
            "first symptoms and repeat every 5-7 days during outbreaks. "
            "Remove and destroy infected plants promptly - do not "
            "compost."
        ),
        "prevention": (
            "Avoid planting near infected potato fields (shared "
            "pathogen). Use resistant varieties where available, stake "
            "plants for airflow, water at the base, and scout regularly "
            "during cool, humid weather."
        ),
    },
    {
        "disease_name": "Tomato Bacterial Spot",
        "crop": "Tomato",
        "category": "bacterial",
        "severity": "moderate",
        "symptoms": (
            "Small, water-soaked, greasy-looking spots on leaves that "
            "turn dark brown with a yellow halo; spots on fruit start as "
            "small raised blisters that become dark, rough, and scabby."
        ),
        "treatment": (
            "Apply copper-based bactericides (often combined with "
            "mancozeb) at the first sign of disease and repeat weekly in "
            "wet weather - copper suppresses but does not cure existing "
            "lesions, so early application matters most. Remove and "
            "destroy severely infected plants."
        ),
        "prevention": (
            "Use certified disease-free seed/transplants, since the "
            "bacterium is seed-borne. Avoid overhead irrigation and "
            "working in fields when foliage is wet (spreads bacteria on "
            "hands/tools). Rotate with non-host crops for at least a "
            "year."
        ),
    },
    {
        "disease_name": "Cassava Mosaic Disease",
        "crop": "Cassava",
        "category": "viral",
        "severity": "severe",
        "symptoms": (
            "Pale yellow-green to dark green mosaic/mottled patches on "
            "leaves, leaf distortion and twisting, reduced leaf size, and "
            "severely stunted plants with drastically reduced tuber yield "
            "(commonly 20-90% loss). Spread by the whitefly Bemisia "
            "tabaci and, mainly, by planting infected cuttings."
        ),
        "treatment": (
            "There is no chemical cure for infected plants. Rogue "
            "(uproot and destroy) infected plants as soon as symptoms are "
            "spotted to reduce the source for whitefly transmission. "
            "Control whitefly vector populations with recommended "
            "insecticides if pressure is high."
        ),
        "prevention": (
            "Use certified virus-free planting material (clean stem "
            "cuttings) rather than replanting cuttings from an infected "
            "field - by far the most effective control, since the disease "
            "spreads mainly through infected cuttings. Plant CMD-"
            "resistant/tolerant varieties, widely promoted in Rwanda and "
            "East Africa. Rogue infected plants early."
        ),
    },
    {
        "disease_name": "Cassava Brown Streak Disease",
        "crop": "Cassava",
        "category": "viral",
        "severity": "severe",
        "symptoms": (
            "Yellow, chlorotic patches along leaf veins, brown streaking/"
            "lesions on stems, and - most damaging - dry, corky brown "
            "necrotic rot inside the storage roots that often isn't "
            "visible until harvest, making tubers inedible even when the "
            "plant looks relatively healthy above ground. Whitefly-"
            "transmitted, like Cassava Mosaic Disease."
        ),
        "treatment": (
            "No chemical treatment exists. Rogue and destroy infected "
            "plants immediately, and harvest roots early if disease is "
            "confirmed to salvage what root quality remains. Control "
            "whitefly vector populations."
        ),
        "prevention": (
            "Plant only certified, virus-tested clean cassava cuttings - "
            "never replant cuttings from a field with any CBSD history. "
            "Use CBSD-tolerant varieties where available. Practice early "
            "rogueing and coordinate with neighboring farms, since "
            "whiteflies move freely between fields."
        ),
    },
    {
        "disease_name": "Banana Xanthomonas Wilt",
        "crop": "Banana",
        "category": "bacterial",
        "severity": "severe",
        "symptoms": (
            "Progressive yellowing and wilting of leaves starting from "
            "the youngest, premature and uneven ripening of bunches, "
            "yellowish bacterial ooze from cut stems/fruit, and eventual "
            "death of the entire mat. One of the most economically "
            "devastating banana diseases in the Great Lakes region, "
            "including Rwanda."
        ),
        "treatment": (
            "No cure once a plant is infected. Immediately cut down and "
            "destroy (bury or burn) the entire infected mat, including "
            "underground corms, to stop the bacteria spreading through "
            "the connected root system. Disinfect all tools (machetes, "
            "knives) with fire or a bleach/detergent solution between "
            "plants and mats."
        ),
        "prevention": (
            "Remove the male bud after the last hand of bananas has "
            "formed, using a forked stick rather than a blade - the "
            "single most effective practice, since insects visiting the "
            "male flower are the main transmission route. Disinfect all "
            "cutting tools between plants. Use only clean, disease-free "
            "planting material (preferably tissue-culture plantlets) and "
            "avoid moving tools or plant material between infected and "
            "healthy fields."
        ),
    },
    {
        "disease_name": "Coffee Leaf Rust",
        "crop": "Coffee",
        "category": "fungal",
        "severity": "severe",
        "symptoms": (
            "Small yellow-orange powdery spots on the underside of "
            "leaves that enlarge into irregular orange-yellow lesions, "
            "with corresponding yellow blotches on the upper leaf "
            "surface; heavy infection causes premature leaf drop, "
            "dieback, and sharply reduced cherry yield the following "
            "season. A major recurring threat to Rwanda's coffee export "
            "sector, especially at lower/warmer altitudes."
        ),
        "treatment": (
            "Apply copper-based fungicides (e.g. copper oxychloride) as "
            "a protectant before/at the onset of the rainy season, and "
            "systemic fungicides (triazoles) for curative control once "
            "rust is established. Prune out heavily infected leaves and "
            "improve canopy airflow."
        ),
        "prevention": (
            "Plant rust-resistant coffee varieties (e.g. Catimor-derived "
            "lines) where available. Maintain balanced shade and "
            "fertilization - overbearing, nutrient-stressed bushes are "
            "far more susceptible. Prune regularly to improve air "
            "circulation and sunlight penetration, and space plantings "
            "adequately."
        ),
    },
    {
        "disease_name": "Bean Anthracnose",
        "crop": "Beans",
        "category": "fungal",
        "severity": "moderate",
        "symptoms": (
            "Dark brown to black sunken lesions with reddish-purple "
            "borders on pods, stems, and leaf veins; on leaves, dark "
            "lesions follow the veins on the underside; heavily infected "
            "seeds show dark, sunken lesions and germinate poorly. "
            "Spreads fast in cool, wet weather, a common concern during "
            "Rwanda's rainy seasons."
        ),
        "treatment": (
            "Apply a protectant fungicide (mancozeb or chlorothalonil) "
            "at first sign of disease and repeat every 7-10 days in wet "
            "weather. Remove and destroy heavily infected plants and "
            "pods; avoid working in bean fields while foliage is wet, "
            "since handling spreads spores."
        ),
        "prevention": (
            "Plant certified disease-free seed - the fungus is strongly "
            "seed-borne, and clean seed is the single most effective "
            "control. Rotate beans with non-legume crops for at least 2 "
            "years. Avoid overhead irrigation and working fields when "
            "wet, and choose anthracnose-resistant varieties where "
            "available."
        ),
    },
]


def seed_treatments(apps, schema_editor):
    DiseaseTreatment = apps.get_model('detection', 'DiseaseTreatment')
    for entry in DISEASE_TREATMENTS:
        DiseaseTreatment.objects.update_or_create(
            disease_name=entry["disease_name"],
            defaults={k: v for k, v in entry.items() if k != "disease_name"},
        )


def remove_seeded_treatments(apps, schema_editor):
    DiseaseTreatment = apps.get_model('detection', 'DiseaseTreatment')
    names = [entry["disease_name"] for entry in DISEASE_TREATMENTS]
    DiseaseTreatment.objects.filter(disease_name__in=names).delete()


class Migration(migrations.Migration):

    dependencies = [
        ('detection', '0004_diseasetreatment'),
    ]

    operations = [
        migrations.RunPython(seed_treatments, remove_seeded_treatments),
    ]
