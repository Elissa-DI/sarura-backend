-- Opaque, DB-persisted refresh tokens issued alongside the access-token JWT on login
-- (POST /api/v1/auth/login) and consumed by the new POST /api/v1/auth/refresh endpoint.
-- Not a JWT itself - just a long random opaque string (see AuthService.signin).
CREATE TABLE refresh_token (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token VARCHAR(512) NOT NULL UNIQUE,
    user_email VARCHAR(255) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT false
);

CREATE INDEX idx_refresh_token_user_email ON refresh_token (user_email);
