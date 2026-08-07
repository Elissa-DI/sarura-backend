CREATE TABLE app_user (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid() ,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(255)
);