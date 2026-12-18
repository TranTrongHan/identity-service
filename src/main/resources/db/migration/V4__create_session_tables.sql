CREATE TABLE account_session (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES account,
    app_id uuid NOT NULL REFERENCES app,
    expired_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

-- Retained until the token version transition.
CREATE TABLE account_logout (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL UNIQUE REFERENCES account,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE app_google_state (
    id uuid PRIMARY KEY,
    app_id uuid NOT NULL REFERENCES app,
    state uuid NOT NULL UNIQUE,
    redirect_uri text NOT NULL,
    expired_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE reset_password_request (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES account,
    app_id uuid NOT NULL REFERENCES app,
    expired_at timestamptz NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);
