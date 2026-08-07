CREATE TABLE folder (
    id SERIAL PRIMARY KEY,
    owner_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_folder_owner_id ON folder(owner_id);

-- Case-insensitive uniqueness per owner - app-level check in FolderService
-- also guards this, but this is the real backstop against race conditions
-- (two concurrent "create folder X" requests slipping past the app check).
CREATE UNIQUE INDEX uq_folder_owner_name_ci ON folder(owner_id, LOWER(name));
