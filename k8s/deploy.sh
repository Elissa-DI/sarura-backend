#!/bin/bash
# Sarura Backend Kubernetes Deployment Script

# Exit on any error
set -e

# Configuration
DOCKER_REGISTRY="your-registry.example.com"  # Replace with your Docker registry
NAMESPACE="sarura-backend"
SERVICES=("config-server" "discovery-server" "user-management" "camera-service" "ai-detection")

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${YELLOW}Starting deployment of Sarura Backend to Kubernetes...${NC}"

# Check if kubectl is installed
if ! command -v kubectl &> /dev/null; then
    echo -e "${RED}kubectl is not installed. Please install it first.${NC}"
    exit 1
fi

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo -e "${RED}Docker is not installed. Please install it first.${NC}"
    exit 1
fi

# Create namespace if it doesn't exist
echo -e "${YELLOW}Creating namespace if it doesn't exist...${NC}"
kubectl apply -f namespace.yaml

# Apply database resources first
echo -e "${YELLOW}Deploying PostgreSQL database...${NC}"
kubectl apply -f postgres-deployment.yaml

# Build and push Docker images
echo -e "${YELLOW}Building and pushing Docker images...${NC}"
for service in "${SERVICES[@]}"; do
    echo -e "${GREEN}Building ${service}...${NC}"
    
    # Determine the directory based on service name
    if [ "$service" == "ai-detection" ]; then
        DIR="../ai_detection_service"
    else
        DIR="../${service//-/-}"
    fi
    
    # Build and push Docker image
    docker build -t ${DOCKER_REGISTRY}/${NAMESPACE}/${service}:latest ${DIR}
    docker push ${DOCKER_REGISTRY}/${NAMESPACE}/${service}:latest
done

# Apply Kubernetes resources in the correct order
echo -e "${YELLOW}Deploying configuration server...${NC}"
sed "s|\${DOCKER_REGISTRY}|${DOCKER_REGISTRY}|g" config-server-deployment.yaml | kubectl apply -f -

echo -e "${YELLOW}Waiting for configuration server to be ready...${NC}"
kubectl -n ${NAMESPACE} wait --for=condition=available --timeout=300s deployment/config-server

echo -e "${YELLOW}Deploying discovery server...${NC}"
sed "s|\${DOCKER_REGISTRY}|${DOCKER_REGISTRY}|g" discovery-server-deployment.yaml | kubectl apply -f -

echo -e "${YELLOW}Waiting for discovery server to be ready...${NC}"
kubectl -n ${NAMESPACE} wait --for=condition=available --timeout=300s deployment/discovery-server

echo -e "${YELLOW}Deploying user management service...${NC}"
sed "s|\${DOCKER_REGISTRY}|${DOCKER_REGISTRY}|g" user-management-deployment.yaml | kubectl apply -f -

echo -e "${YELLOW}Deploying camera service...${NC}"
sed "s|\${DOCKER_REGISTRY}|${DOCKER_REGISTRY}|g" camera-service-deployment.yaml | kubectl apply -f -

echo -e "${YELLOW}Deploying AI detection service...${NC}"
sed "s|\${DOCKER_REGISTRY}|${DOCKER_REGISTRY}|g" ai-detection-deployment.yaml | kubectl apply -f -

echo -e "${YELLOW}Deploying ingress...${NC}"
kubectl apply -f ingress.yaml

echo -e "${GREEN}Deployment completed successfully!${NC}"
echo -e "${YELLOW}You can access the application at: https://api.sarura.example.com${NC}"
echo -e "${YELLOW}To check the status of the deployments, run:${NC}"
echo -e "kubectl -n ${NAMESPACE} get pods"
echo -e "kubectl -n ${NAMESPACE} get services"
echo -e "kubectl -n ${NAMESPACE} get ingress"

# Add instructions for monitoring
echo -e "${YELLOW}To monitor the application, you can access:${NC}"
echo -e "- Eureka Dashboard: https://api.sarura.example.com/eureka"
echo -e "- Spring Boot Actuator: https://api.sarura.example.com/api/users/actuator/health"