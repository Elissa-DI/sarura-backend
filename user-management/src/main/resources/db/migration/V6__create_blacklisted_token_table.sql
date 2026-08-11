-- Replaces JwtService's old in-memory HashSet token-invalidation blacklist, which did
-- not survive a service restart and was never shared across multiple instances of this
-- service. expires_at mirrors the blacklisted access token's own JWT `exp` claim, so the
-- scheduled cleanup job (tasks/DeleteExpiredBlacklistedTokens) knows when a row is safe
-- to purge.
CREATE TABLE blacklisted_token (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    token TEXT NOT NULL UNIQUE,
    blacklisted_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_blacklisted_token_expires_at ON blacklisted_token (expires_at);
