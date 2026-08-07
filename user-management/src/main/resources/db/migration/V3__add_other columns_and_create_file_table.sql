-- Add columns to app_user
ALTER TABLE app_user
    ADD COLUMN phone_number VARCHAR,
    ADD COLUMN activation_expires_at TIMESTAMP;

-- Create files table
CREATE TABLE files (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       name VARCHAR(255),
                       path INT,
                       size INT,
                       size_type VARCHAR(255)
);

-- Add profile_picture_id column and foreign key constraint
ALTER TABLE app_user
    ADD COLUMN profile_picture_id UUID;

ALTER TABLE app_user
    ADD CONSTRAINT fk_profile_picture
        FOREIGN KEY (profile_picture_id) REFERENCES files(id);


