-- Manual admin seed for local/dev databases.
--
-- This is NOT a Flyway migration and does not run automatically - the app
-- already self-seeds one admin on every boot via AdminBootstrapRunner, driven
-- by the ADMIN_BOOTSTRAP_EMAIL / ADMIN_BOOTSTRAP_PASSWORD env vars. Use this
-- script instead when you need an admin row in the database WITHOUT starting
-- the Spring Boot app first (e.g. seeding a fresh DB for manual psql/DBeaver
-- testing, or a CI fixture).
--
-- Login: admin@sarura.local / AdminSeed@123
-- The password hash below is bcrypt (strength 10) for "AdminSeed@123" -
-- change it (and re-hash) before using this anywhere but a local/dev DB.
--
-- Run with:
--   docker exec -i sarura-postgres psql -U pacifique -d sarura_users_db -f /dev/stdin < seed_admin.sql
-- or, if running Postgres natively:
--   psql -U pacifique -d sarura_users_db -f seed_admin.sql

INSERT INTO app_user (
    id, full_name, email, password, role, phone,
    email_verified, phone_verified, enabled
)
SELECT
    gen_random_uuid(),
    'Sarura Admin',
    'admin@sarura.local',
    '$2b$10$GVCY72IlRIejGmainifuh.dP3IgzgSJWyufB6BYn/vPvv3fnh6luW',
    'ADMIN',
    '250000000000',
    true,
    true,
    true
WHERE NOT EXISTS (
    SELECT 1 FROM app_user WHERE email = 'admin@sarura.local'
);
