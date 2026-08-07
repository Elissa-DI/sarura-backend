CREATE TABLE field (
    id SERIAL PRIMARY KEY,
    owner_id UUID NOT NULL,
    name VARCHAR(255) NOT NULL,
    boundary TEXT NOT NULL,
    area_hectares DOUBLE PRECISION,
    created_at TIMESTAMP
);

CREATE INDEX idx_field_owner_id ON field(owner_id);
