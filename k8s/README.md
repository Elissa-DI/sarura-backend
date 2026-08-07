# Sarura Backend Kubernetes Deployment

This directory contains Kubernetes configuration files for deploying the Sarura Backend microservices to a Kubernetes cluster.

## Architecture

The Sarura Backend consists of the following microservices:

1. **Configuration Server**: Spring Cloud Config server that provides centralized configuration for all services
2. **Discovery Server**: Eureka service registry for service discovery
3. **User Management Service**: Handles user authentication, registration, and profile management
4. **Camera Service**: Manages camera data and integrates with the AI detection service
5. **AI Detection Service**: Django application that performs AI-based detection on images
6. **PostgreSQL Database**: Stores user data and other persistent information

## Prerequisites

- Kubernetes cluster (v1.19+)
- kubectl configured to communicate with your cluster
- Docker installed locally
- Docker registry accessible from your Kubernetes cluster

## Deployment

### 1. Update Configuration

Before deploying, update the following:

1. In `ingress.yaml`, replace `api.sarura.example.com` with your actual domain name
2. In `deploy.sh`, update the `DOCKER_REGISTRY` variable with your Docker registry URL

### 2. Create Kubernetes Secrets (Optional)

The deployment files include secrets for database credentials and JWT tokens. For production, you should create these secrets separately:

```bash
# Create PostgreSQL secrets
kubectl create secret generic postgres-secrets \
  --namespace=sarura-backend \
  --from-literal=username=your_db_username \
  --from-literal=password=your_secure_password

# Create JWT secret
kubectl create secret generic user-management-secrets \
  --namespace=sarura-backend \
  --from-literal=jwt-secret=your_secure_jwt_secret
```

### 3. Run the Deployment Script

Make the script executable and run it:

```bash
chmod +x deploy.sh
./deploy.sh
```

The script will:
- Create the namespace
- Deploy PostgreSQL
- Build and push Docker images for all services
- Deploy services in the correct order
- Configure the ingress

### 4. Verify Deployment

Check the status of your deployments:

```bash
kubectl -n sarura-backend get pods
kubectl -n sarura-backend get services
kubectl -n sarura-backend get ingress
```

## Accessing the Application

Once deployed, you can access the application at:

- API Gateway: https://api.sarura.example.com
- Eureka Dashboard: https://api.sarura.example.com/eureka

## Monitoring

The services expose health endpoints through Spring Boot Actuator:

- User Management: https://api.sarura.example.com/api/users/actuator/health
- Camera Service: https://api.sarura.example.com/api/cameras/actuator/health

## Scaling

You can scale the services by updating the `replicas` field in the deployment files or using the kubectl scale command:

```bash
kubectl -n sarura-backend scale deployment user-management --replicas=3
```

## Troubleshooting

If you encounter issues:

1. Check pod logs:
   ```bash
   kubectl -n sarura-backend logs <pod-name>
   ```

2. Check pod status:
   ```bash
   kubectl -n sarura-backend describe pod <pod-name>
   ```

3. Verify service connectivity:
   ```bash
   kubectl -n sarura-backend exec -it <pod-name> -- curl <service-name>:<port>
   ```

## Security Considerations

For production deployments:

1. Use proper TLS certificates for the ingress
2. Restrict allowed hosts in the AI detection service
3. Use more secure passwords and JWT secrets
4. Consider implementing network policies to restrict pod-to-pod communication
5. Use a proper secrets management solution instead of Kubernetes secrets for sensitive data