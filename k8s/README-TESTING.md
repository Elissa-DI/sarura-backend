# Testing Your Kubernetes Deployment

This document provides instructions on how to test if your Kubernetes deployment is working correctly.

## Prerequisites

Before testing, make sure you have:

1. A Kubernetes cluster set up and running
2. `kubectl` installed and configured to communicate with your cluster
3. Deployed the Sarura Backend application using the `deploy.sh` script

## Making the Scripts Executable

Before you can run the scripts, you need to make them executable:

```bash
# Navigate to the k8s directory
cd /path/to/sarura-backend/k8s

# Make the scripts executable
chmod +x deploy.sh
chmod +x test-deployment.sh
```

## Deployment Process

To deploy the application:

1. Update the Docker registry in `deploy.sh` to point to your registry:
   ```bash
   # Edit the DOCKER_REGISTRY variable in deploy.sh
   DOCKER_REGISTRY="your-registry.example.com"  # Replace with your Docker registry
   ```

2. Run the deployment script:
   ```bash
   ./deploy.sh
   ```

## Testing the Deployment

After deployment, you can test if everything is working correctly:

1. Run the test script:
   ```bash
   ./test-deployment.sh
   ```

2. The script will check:
   - If all deployments are running with the correct number of pods
   - If all services are properly configured
   - If the ingress is set up correctly
   - If there are any errors in the pod logs
   - If service endpoints are accessible

3. The script will provide a summary of the deployment status and instructions for more detailed testing.

## Manual Testing

You can also manually test the deployment:

1. Check if all pods are running:
   ```bash
   kubectl -n sarura-backend get pods
   ```

2. Check if all services are available:
   ```bash
   kubectl -n sarura-backend get services
   ```

3. Check if the ingress is configured:
   ```bash
   kubectl -n sarura-backend get ingress
   ```

4. Check the logs of a specific pod:
   ```bash
   kubectl -n sarura-backend logs <pod-name>
   ```

5. Test service endpoints:
   ```bash
   # Get the ingress host
   INGRESS_HOST=$(kubectl -n sarura-backend get ingress sarura-backend-ingress -o jsonpath='{.spec.rules[0].host}')
   
   # Test user registration
   curl -X POST https://$INGRESS_HOST/api/users/register \
     -d '{"username":"test","email":"test@example.com","password":"password"}' \
     -H 'Content-Type: application/json'
   
   # Test user login
   curl -X POST https://$INGRESS_HOST/api/users/login \
     -d '{"email":"test@example.com","password":"password"}' \
     -H 'Content-Type: application/json'
   
   # Test camera service (requires authentication token)
   curl -X GET https://$INGRESS_HOST/api/cameras \
     -H 'Authorization: Bearer <token>'
   ```

## Troubleshooting

If you encounter issues:

1. Check if the namespace exists:
   ```bash
   kubectl get namespace sarura-backend
   ```

2. Check the status of deployments:
   ```bash
   kubectl -n sarura-backend describe deployment <deployment-name>
   ```

3. Check the status of pods:
   ```bash
   kubectl -n sarura-backend describe pod <pod-name>
   ```

4. Check the logs for errors:
   ```bash
   kubectl -n sarura-backend logs <pod-name>
   ```

5. Check if services are correctly configured:
   ```bash
   kubectl -n sarura-backend describe service <service-name>
   ```

6. Check if the ingress is correctly configured:
   ```bash
   kubectl -n sarura-backend describe ingress sarura-backend-ingress
   ```

## Accessing the Application

Once deployed, you can access the application at:

- API Gateway: `https://api.sarura.example.com` (replace with your actual domain)
- Eureka Dashboard: `https://api.sarura.example.com/eureka`
- Spring Boot Actuator: `https://api.sarura.example.com/api/users/actuator/health`