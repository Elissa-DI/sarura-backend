from confluent_kafka import Consumer, KafkaError,Producer
import json
import os
import requests
from django.core.management.base import BaseCommand
from tensorflow.keras.models import load_model
import numpy as np
from PIL import Image
from io import BytesIO


PLANT_ID_API_URL = "https://plant.id/api/v3/health_assessment?details=local_name,description,url,treatment,classification,common_names,cause"
PLANT_ID_API_KEY = os.getenv("PLANT_ID_API_KEY")
KAFKA_BROKER = os.getenv("KAFKA_BROKER", "localhost:9092")

model= load_model("plant_disease_prediction_model.h5")

class Command(BaseCommand):
    help= "Kafka Consumer for AI Detection Service"
    
    def handle(self, *args, **options):
        consumer= Consumer({
            "bootstrap.servers": KAFKA_BROKER,
            "group.id": "ai-detection-group",
            "auto.offset.reset": "earliest"
        })
        consumer.subscribe(["image-uploaded"])
        
        while True:
            msg = consumer.poll(1.0)
            if msg is None:
                continue
            if msg.error():
                if msg.error().code() == KafkaError._PARTITION_EOF:
                    continue
                else:
                    print(f"Error: {msg.error()}")
                    break
                
            image_url= msg.value().decode("utf-8")
            self.stdout.write(f"Processing image:{image_url}")
            response= requests.get(image_url)
            if response.status_code != 200:
                self.stdout.write(f"Failed to download image from {image_url}")
                continue
            # Process the image
            img= Image.open(BytesIO(response.content)).resize((224,224))
            img_array= np.array(img)/255.0
            img_array= np.expand_dims(img_array,axis=0)
            
            # Prediction of the disease
            predictions= model.predict(img_array)
            confidence= np.max(predictions)
            disease= np.argmax(predictions)
            
            # Send detection results back to kafka
            detection_result= {
                "image_url": image_url,
                "disease" : f"Disease {disease}",
                "confidence": f"{confidence * 100:.2f}"
                
            }
            self.send_kafka_event("ai-detections",json.dumps(detection_result))
            
    def send_kafka_event(self, topic, message):
        producer=Producer({'bootstrap.servers': KAFKA_BROKER})
        producer.produce(topic,value=message)
        producer.flush()