-- Support both a clean V4 schema and the tables previously created by Hibernate.
ALTER TABLE app
    ADD COLUMN IF NOT EXISTS google_client_id VARCHAR(200),
    ADD COLUMN IF NOT EXISTS google_client_secret VARCHAR(200),
    ADD COLUMN IF NOT EXISTS google_allowed_domain VARCHAR(200),
    ADD COLUMN IF NOT EXISTS reset_password_url_template VARCHAR(500);

CREATE TABLE IF NOT EXISTS app_google_state (
    id UUID PRIMARY KEY,
    app_id UUID NOT NULL,
    state UUID NOT NULL,
    redirect_uri TEXT NOT NULL,
    expired_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS reset_password_request (
    id UUID PRIMARY KEY,
    app_id UUID NOT NULL,
    account_id UUID NOT NULL,
    expired_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL
);

-- CREATE TABLE IF NOT EXISTS leaves existing column definitions untouched.
ALTER TABLE app_google_state
    ALTER COLUMN redirect_uri TYPE TEXT,
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

ALTER TABLE reset_password_request
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

-- PostgreSQL has no ADD CONSTRAINT IF NOT EXISTS. Check each target table.
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conrelid = 'app_google_state'::regclass AND conname = 'fk_google_state_app') THEN
        ALTER TABLE app_google_state ADD CONSTRAINT fk_google_state_app
            FOREIGN KEY (app_id) REFERENCES app(id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conrelid = 'reset_password_request'::regclass AND conname = 'fk_reset_pw_app') THEN
        ALTER TABLE reset_password_request ADD CONSTRAINT fk_reset_pw_app
            FOREIGN KEY (app_id) REFERENCES app(id);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint
                   WHERE conrelid = 'reset_password_request'::regclass AND conname = 'fk_reset_pw_account') THEN
        ALTER TABLE reset_password_request ADD CONSTRAINT fk_reset_pw_account
            FOREIGN KEY (account_id) REFERENCES account(id);
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS idx_google_state_lookup ON app_google_state(app_id, state);
CREATE INDEX IF NOT EXISTS idx_reset_pw_expired ON reset_password_request(expired_at);
