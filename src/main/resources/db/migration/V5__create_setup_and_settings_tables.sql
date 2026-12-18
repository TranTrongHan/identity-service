CREATE TABLE setting (
    code varchar(100) PRIMARY KEY,
    value varchar(500),
    description varchar(500)
);

INSERT INTO setting (code, value) VALUES
    ('MAX_WRONG_LOGIN_ALLOWED', '3'),
    ('WAIT_MINUTE_PER_WRONG_LOGIN', '5');

CREATE TABLE setup_state (
    singleton boolean PRIMARY KEY CHECK (singleton),
    initialized_at timestamptz
);

INSERT INTO setup_state (singleton) VALUES (true);
