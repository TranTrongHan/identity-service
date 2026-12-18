CREATE TABLE account (
    id uuid PRIMARY KEY,
    name varchar(200) NOT NULL,
    avatar_url text,
    secret_key varchar(100) NOT NULL,
    password varchar(100),
    wrong_login_count integer NOT NULL DEFAULT 0 CHECK (wrong_login_count >= 0),
    access_denied_until timestamptz,
    token_version bigint NOT NULL DEFAULT 0 CHECK (token_version >= 0),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE account_auth (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES account,
    field_type integer NOT NULL CHECK (field_type IN (1, 2, 3)),
    field_value varchar(200) NOT NULL,
    UNIQUE (field_type, field_value),
    UNIQUE (account_id, field_type),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);
