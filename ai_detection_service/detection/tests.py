from django.test import TestCase

# Create your tests here.


# @app.post("/predict")
# async def predict(file: UploadFile = File(...)):
#     # Load and preprocess image
#     image = Image.open(file.file).resize((224, 224))  # Ensure the size matches your model's input
#     image_array = img_to_array(image) / 255.0
#     image_array = np.expand_dims(image_array, axis=0)
    
#     # Get prediction from your model
#     prediction = model.predict(image_array)
#     confidence = np.max(prediction)  # Confidence score
#     disease_class = np.argmax(prediction)  # Predicted class (adjust based on your labels)

#     # Map class index to disease name (customize based on your model's training)
#     disease_map = {0: "Healthy", 1: "Powdery Mildew", 2: "Leaf Spot", 3: "Rust"}  # Example
#     predicted_disease = disease_map.get(disease_class, "Unknown")

#     # Send image to Plant.id API
#     files = {"images": (file.filename, file.file, file.content_type)}
#     response = requests.post(
#         PLANT_ID_API_URL,
#         headers={"Authorization": f"Bearer {PLANT_ID_API_KEY}"},
#         files=files
#     )
#     plant_id_results = response.json()

#     # Combine results
#     result = {
#         "model_prediction": {
#             "disease": predicted_disease,
#             "confidence": round(confidence * 100, 2)
#         },
#         "plant_id_results": plant_id_results
#     }
    
#     return result