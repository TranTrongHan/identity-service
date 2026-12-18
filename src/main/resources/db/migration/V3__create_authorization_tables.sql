CREATE TABLE app_role (
    id uuid PRIMARY KEY,
    app_id uuid NOT NULL REFERENCES app,
    code varchar(100) NOT NULL,
    name varchar(200) NOT NULL,
    UNIQUE (app_id, id),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE app_permission (
    id uuid PRIMARY KEY,
    app_id uuid NOT NULL REFERENCES app,
    code varchar(100) NOT NULL,
    name varchar(200) NOT NULL,
    group_name varchar(500),
    description text,
    include_permission_codes jsonb,
    UNIQUE (app_id, id),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE app_role_permission (
    id uuid PRIMARY KEY,
    app_id uuid NOT NULL,
    role_id uuid NOT NULL,
    permission_id uuid NOT NULL,
    FOREIGN KEY (app_id, role_id) REFERENCES app_role (app_id, id),
    FOREIGN KEY (app_id, permission_id) REFERENCES app_permission (app_id, id),
    UNIQUE (role_id, permission_id),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);

CREATE TABLE app_access (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES account,
    app_id uuid NOT NULL REFERENCES app,
    role_id uuid,
    scope text NOT NULL DEFAULT '',
    FOREIGN KEY (app_id, role_id) REFERENCES app_role (app_id, id),
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    created_by varchar(255),
    updated_by varchar(255),
    deleted_at timestamptz
);
