import os
import json
from celery import shared_task
from kafka import KafkaProducer
import requests



KAFKA_BROKER_URL = os.getenv("KAFKA_BROKER_URL", "localhost:9092")
KAFKA_DETECTION_TOPIC = "ai-detections"
PLANT_ID_API_KEY = os.getenv("PLANT_ID_API_KEY")


producer= KafkaProducer(
     bootstrap_servers=[KAFKA_BROKER_URL],
    value_serializer=lambda x: json.dumps(x).encode("utf-8"),
)

@shared_task
def analyze_image(image_url):
    try:
        headers= {
            "Api-Key": PLANT_ID_API_KEY,
            "Content-Type":"application/json"
        }
        payload= {"image_url": image_url}
        response = requests.post(
            "https://api.plant.id/v2/identify", json=payload, headers=headers
        )
        
        if response.status_code == 200:
            result = response.json()
            print("AI Detection Success:", result)
            producer.send(KAFKA_DETECTION_TOPIC, result)
        else:
            print("AI Detection Failed:", response.text)
    
    except Exception as e: 
        
        print("Error while analyzing image:", str(e))