-- Align tables originally created by Hibernate with the definitions in V1.
ALTER TABLE account
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW(),
    ALTER COLUMN avatar_url TYPE TEXT,
    ALTER COLUMN wrong_login_count SET DEFAULT 0;

ALTER TABLE account_auth
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

ALTER TABLE account_session
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

ALTER TABLE app
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW(),
    ALTER COLUMN description TYPE TEXT,
    ALTER COLUMN token_lifetime_minutes SET DEFAULT 15,
    ALTER COLUMN session_lifetime_minutes SET DEFAULT 1440;

ALTER TABLE app_access
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW(),
    ALTER COLUMN scope TYPE TEXT,
    ALTER COLUMN scope SET DEFAULT '';

ALTER TABLE app_permission
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW(),
    ALTER COLUMN description TYPE TEXT;

ALTER TABLE app_role
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

ALTER TABLE app_role_permission
    ALTER COLUMN id SET DEFAULT gen_random_uuid();
