FROM python:3.11

WORKDIR /app

# Install 
RUN apt-get update && apt-get install -y \
    curl \
    postgresql-client \
    gcc \
    g++ \
    libpq-dev \
    && rm -rf /var/lib/apt/lists/*




# Copy requirements first (for better layer caching)
COPY requirements.txt .

# Install Python dependencies with timeout and retries
RUN pip install --no-cache-dir \
    --timeout=1000 \
    --retries=10 \
    -r requirements.txt

# Copy application files
COPY . .

# Create media directory
RUN mkdir -p /app/media/downloads

# Expose port
EXPOSE 8000

# Health check
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
  CMD curl -f http://localhost:8000/health/ || exit 1

# Run with gunicorn (no migrations since you don't use a database)

CMD ["/bin/bash", "-c", "until pg_isready -h ${DB_HOST} -p ${DB_PORT}; do sleep 1; done && python manage.py makemigrations && python manage.py migrate && gunicorn --bind 0.0.0.0:8000 --workers 2 --timeout 120 ai_detection_service.wsgi:application"]