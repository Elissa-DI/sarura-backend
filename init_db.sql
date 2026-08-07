-- Auth DB
CREATE DATABASE sarura_users_db;

-- Activities DB (renamed from activities_db to match activities-service.yml's configured datasource)
CREATE DATABASE sarura_activities_db;

-- Notifications DB
CREATE DATABASE notifications_db;

-- AI detection DB (Django)
CREATE DATABASE disease_detection;

-- Markets DB
CREATE DATABASE sarura_markets_db;

-- Camera DB (folders - camera-service's first-ever persistence, images
-- themselves stay in S3, only the Folder table lives here)
CREATE DATABASE sarura_camera_db;

GRANT ALL PRIVILEGES ON DATABASE sarura_users_db TO pacifique;
GRANT ALL PRIVILEGES ON DATABASE sarura_activities_db TO pacifique;
GRANT ALL PRIVILEGES ON DATABASE notifications_db TO pacifique;
GRANT ALL PRIVILEGES ON DATABASE disease_detection TO pacifique;
GRANT ALL PRIVILEGES ON DATABASE sarura_markets_db TO pacifique;
GRANT ALL PRIVILEGES ON DATABASE sarura_camera_db TO pacifique;
