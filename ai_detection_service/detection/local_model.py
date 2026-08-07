"""
Local ML model inference for plant disease detection ("Day 5").

This is an ALTERNATIVE prediction source to the Plant.id third-party API
used by `disease_detect()` in views.py — see `settings.USE_LOCAL_MODEL` for
why it's off by default. Wraps the MobileNetV2 transfer-learning model
trained in `Plant-Detection-Model/training/` (see that repo's CLAUDE.md for
the full training story, dataset, and metrics).

Model contract (do not change without retraining — see the model's own
CLAUDE.md, this is a fixed artifact):
- Input: 160x160 RGB, raw [0, 255] float32. MobileNetV2-style rescaling to
  [-1, 1] is baked into the saved model graph (a `layers.Rescaling` layer),
  so callers just resize/cast — no external normalization needed.
- Output: softmax over 27 PlantDoc-taxonomy classes (see class_indices.json
  next to the model file). argmax -> label, that index's probability ->
  confidence.
- Real measured held-out test accuracy: 41.5% (vs. ~3.7% random-chance
  baseline for 27 classes). Real signal, nowhere near production quality on
  its own, and this taxonomy does NOT line up with Plant.id's disease names
  or with the 38-class PlantVillage vocabulary used by
  `detection/models.py`'s `DiseaseTreatment` seed data.

Loading is lazy and cached at module level: the model (and TensorFlow
itself) is only imported/loaded the first time `predict()` is actually
called, so a deployment running with the default `USE_LOCAL_MODEL=False`
never pays the TensorFlow import/load cost and never needs the model file
to even be present.
"""
import json
import os
from io import BytesIO

MODEL_DIR = os.path.join(os.path.dirname(__file__), "ml_models")
MODEL_PATH = os.path.join(MODEL_DIR, "plant_disease_prediction_model.keras")
CLASS_INDICES_PATH = os.path.join(MODEL_DIR, "class_indices.json")
IMG_SIZE = 160

# Module-level cache so the (slow) model load only happens once per process,
# not once per request.
_model = None
_class_indices = None
_load_failed = False  # sticky, so a failed load doesn't retry model.load() on every request


def _load():
    """Load the model + class map once and cache at module level.

    Returns (model, class_indices) on success, or (None, None) if the model
    files are missing or loading fails for any reason. Never raises —
    "unavailable" is treated as a normal, expected outcome so callers (and
    disease_detect()) can fall back to Plant.id cleanly.
    """
    global _model, _class_indices, _load_failed

    if _model is not None and _class_indices is not None:
        return _model, _class_indices

    if _load_failed:
        return None, None

    if not os.path.exists(MODEL_PATH) or not os.path.exists(CLASS_INDICES_PATH):
        print(f"[local_model] Model files not found under {MODEL_DIR} - local model unavailable, "
              f"disease_detect() will fall back to Plant.id.")
        _load_failed = True
        return None, None

    try:
        # Imported lazily (not at module top) so simply importing this
        # module — which views.py always does — never pulls TensorFlow in
        # when USE_LOCAL_MODEL is off.
        import tensorflow as tf

        model = tf.keras.models.load_model(MODEL_PATH)
        with open(CLASS_INDICES_PATH, "r") as f:
            class_indices = json.load(f)

        _model = model
        _class_indices = class_indices
        print("[local_model] Local model loaded successfully.")
        return _model, _class_indices
    except Exception as e:
        print(f"[local_model] Failed to load local model ({e.__class__.__name__}: {e}) - "
              f"disease_detect() will fall back to Plant.id.")
        _load_failed = True
        return None, None


def predict(image_bytes):
    """Run local inference on raw image bytes (as downloaded from the
    submitted image_url in disease_detect()).

    Returns {"label": str, "confidence": float} (confidence in [0, 1]) on
    success, or None if the model isn't available or inference fails for
    any reason. Never raises — callers should treat None as "fall back to
    Plant.id", not as an error to propagate.
    """
    model, class_indices = _load()
    if model is None:
        return None

    try:
        import numpy as np
        from PIL import Image

        img = Image.open(BytesIO(image_bytes)).convert("RGB").resize((IMG_SIZE, IMG_SIZE))
        # Raw [0, 255] float32 - rescaling to [-1, 1] happens inside the
        # model graph itself, so no /255. or other normalization here.
        img_array = np.asarray(img, dtype=np.float32)
        img_array = np.expand_dims(img_array, axis=0)  # add batch dim

        predictions = model.predict(img_array, verbose=0)[0]
        idx = int(np.argmax(predictions))
        confidence = float(predictions[idx])
        label = class_indices.get(str(idx), f"Unknown class {idx}")

        return {"label": label, "confidence": confidence}
    except Exception as e:
        print(f"[local_model] Inference failed ({e.__class__.__name__}: {e}) - "
              f"disease_detect() will fall back to Plant.id.")
        return None
