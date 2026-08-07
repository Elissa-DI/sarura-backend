-- Email verification (reuses the existing activation_code/activation_code_expires_at
-- pair, added here so existing rows get a sane default).
ALTER TABLE app_user
    ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT true;

-- Password reset gets its own code pair, separate from the email-verification one.
ALTER TABLE app_user
    ADD COLUMN reset_code VARCHAR,
    ADD COLUMN reset_code_expires_at TIMESTAMP;

-- Phone verification (OTP delivery is stubbed/logged until an SMS provider is configured).
ALTER TABLE app_user
    ADD COLUMN phone_verified BOOLEAN NOT NULL DEFAULT true,
    ADD COLUMN phone_verification_code VARCHAR,
    ADD COLUMN phone_verification_code_expires_at TIMESTAMP;

-- Account enable/disable, used by admin soft-delete.
ALTER TABLE app_user
    ADD COLUMN enabled BOOLEAN NOT NULL DEFAULT true;
