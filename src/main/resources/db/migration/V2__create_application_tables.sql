CREATE TABLE app (
    id uuid PRIMARY KEY,
    code varchar(100) NOT NULL UNIQUE,
    name varchar(200) NOT NULL,
    description text,
    signing_key varchar(128) NOT NULL CHECK (octet_length(signing_key) >= 32),
    token_lifetime_minutes integer NOT NULL CHECK (token_lifetime_minutes > 0),
    session_lifetime_minutes integer NOT NULL CHECK (session_lifetime_minutes > 0),
    google_client_id varchar(200),
    google_client_secret varchar(200),
    google_allowed_domain varchar(200),
    reset_password_url_template varchar(500),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);
