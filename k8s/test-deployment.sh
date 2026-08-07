#!/bin/bash
# Sarura Backend Kubernetes Deployment Test Script

# Configuration
NAMESPACE="sarura-backend"
SERVICES=("config-server" "discovery-server" "user-management" "camera-service" "ai-detection" "postgres")

# Colors for output
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${YELLOW}Testing Sarura Backend Kubernetes Deployment...${NC}"

# Check if kubectl is installed
if ! command -v kubectl &> /dev/null; then
    echo -e "${RED}kubectl is not installed. Please install it first.${NC}"
    exit 1
fi

# Check if namespace exists
if ! kubectl get namespace ${NAMESPACE} &> /dev/null; then
    echo -e "${RED}Namespace ${NAMESPACE} does not exist. Run deploy.sh first.${NC}"
    exit 1
fi

# Check deployments
echo -e "\n${YELLOW}Checking deployments:${NC}"
for service in "${SERVICES[@]}"; do
    if kubectl -n ${NAMESPACE} get deployment ${service} &> /dev/null; then
        READY=$(kubectl -n ${NAMESPACE} get deployment ${service} -o jsonpath='{.status.readyReplicas}')
        TOTAL=$(kubectl -n ${NAMESPACE} get deployment ${service} -o jsonpath='{.status.replicas}')
        if [ "$READY" == "$TOTAL" ] && [ "$READY" != "0" ]; then
            echo -e "${GREEN}✓ ${service}: ${READY}/${TOTAL} pods ready${NC}"
        else
            echo -e "${RED}✗ ${service}: ${READY:-0}/${TOTAL} pods ready${NC}"
        fi
    else
        echo -e "${RED}✗ ${service}: Deployment not found${NC}"
    fi
done

# Check services
echo -e "\n${YELLOW}Checking services:${NC}"
for service in "${SERVICES[@]}"; do
    if kubectl -n ${NAMESPACE} get service ${service} &> /dev/null; then
        PORT=$(kubectl -n ${NAMESPACE} get service ${service} -o jsonpath='{.spec.ports[0].port}')
        TYPE=$(kubectl -n ${NAMESPACE} get service ${service} -o jsonpath='{.spec.type}')
        echo -e "${GREEN}✓ ${service}: ${TYPE} service on port ${PORT}${NC}"
    else
        echo -e "${RED}✗ ${service}: Service not found${NC}"
    fi
done

# Check ingress
echo -e "\n${YELLOW}Checking ingress:${NC}"
if kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress &> /dev/null; then
    HOST=$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}')
    echo -e "${GREEN}✓ Ingress configured for host: ${HOST}${NC}"
else
    echo -e "${RED}✗ Ingress not found${NC}"
fi

# Check pod logs for errors
echo -e "\n${YELLOW}Checking for errors in pod logs (last 5 minutes):${NC}"
PODS=$(kubectl -n ${NAMESPACE} get pods -o jsonpath='{.items[*].metadata.name}')
ERROR_COUNT=0
for pod in ${PODS}; do
    ERRORS=$(kubectl -n ${NAMESPACE} logs --since=5m ${pod} 2>&1 | grep -i "error\|exception" | wc -l)
    if [ "$ERRORS" -gt "0" ]; then
        echo -e "${RED}✗ ${pod}: ${ERRORS} errors found${NC}"
        echo -e "${YELLOW}  Sample errors:${NC}"
        kubectl -n ${NAMESPACE} logs --since=5m ${pod} | grep -i "error\|exception" | head -3 | sed 's/^/  /'
        ERROR_COUNT=$((ERROR_COUNT + 1))
    else
        echo -e "${GREEN}✓ ${pod}: No errors found${NC}"
    fi
done

# Test service endpoints
echo -e "\n${YELLOW}Testing service endpoints:${NC}"
# Test Eureka
echo -e "${YELLOW}Testing Eureka endpoint:${NC}"
if kubectl -n ${NAMESPACE} get pods -l app=discovery-server -o jsonpath='{.items[0].metadata.name}' &> /dev/null; then
    EUREKA_POD=$(kubectl -n ${NAMESPACE} get pods -l app=discovery-server -o jsonpath='{.items[0].metadata.name}')
    kubectl -n ${NAMESPACE} exec ${EUREKA_POD} -- curl -s -o /dev/null -w "%{http_code}" http://discovery-server:8761/eureka/apps > /tmp/status
    STATUS=$(cat /tmp/status)
    if [ "$STATUS" == "200" ]; then
        echo -e "${GREEN}✓ Eureka endpoint is accessible${NC}"
    else
        echo -e "${RED}✗ Eureka endpoint returned status ${STATUS}${NC}"
    fi
else
    echo -e "${RED}✗ No Eureka pod found${NC}"
fi

# Test User Management
echo -e "${YELLOW}Testing User Management health endpoint:${NC}"
if kubectl -n ${NAMESPACE} get pods -l app=user-management -o jsonpath='{.items[0].metadata.name}' &> /dev/null; then
    USER_POD=$(kubectl -n ${NAMESPACE} get pods -l app=user-management -o jsonpath='{.items[0].metadata.name}')
    kubectl -n ${NAMESPACE} exec ${USER_POD} -- curl -s -o /dev/null -w "%{http_code}" http://user-management:8822/actuator/health > /tmp/status
    STATUS=$(cat /tmp/status)
    if [ "$STATUS" == "200" ]; then
        echo -e "${GREEN}✓ User Management health endpoint is accessible${NC}"
    else
        echo -e "${RED}✗ User Management health endpoint returned status ${STATUS}${NC}"
    fi
else
    echo -e "${RED}✗ No User Management pod found${NC}"
fi

# Summary
echo -e "\n${YELLOW}Deployment Test Summary:${NC}"
if [ "$ERROR_COUNT" -gt "0" ]; then
    echo -e "${RED}✗ Found ${ERROR_COUNT} services with errors${NC}"
    echo -e "${YELLOW}Check the logs for more details:${NC}"
    echo -e "kubectl -n ${NAMESPACE} logs <pod-name>"
else
    echo -e "${GREEN}✓ All services appear to be running correctly${NC}"
fi

echo -e "\n${YELLOW}To access the application:${NC}"
echo -e "- API Gateway: https://$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}' 2>/dev/null || echo 'api.sarura.example.com')"
echo -e "- Eureka Dashboard: https://$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}' 2>/dev/null || echo 'api.sarura.example.com')/eureka"

echo -e "\n${YELLOW}For more detailed testing:${NC}"
echo -e "1. Test user registration: curl -X POST https://$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}' 2>/dev/null || echo 'api.sarura.example.com')/api/users/register -d '{\"username\":\"test\",\"email\":\"test@example.com\",\"password\":\"password\"}' -H 'Content-Type: application/json'"
echo -e "2. Test user login: curl -X POST https://$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}' 2>/dev/null || echo 'api.sarura.example.com')/api/users/login -d '{\"email\":\"test@example.com\",\"password\":\"password\"}' -H 'Content-Type: application/json'"
echo -e "3. Test camera service: curl -X GET https://$(kubectl -n ${NAMESPACE} get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}' 2>/dev/null || echo 'api.sarura.example.com')/api/cameras -H 'Authorization: Bearer <token>'"