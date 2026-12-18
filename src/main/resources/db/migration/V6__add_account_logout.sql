-- Hibernate already created this table and its foreign key on existing installations.
CREATE TABLE IF NOT EXISTS account_logout (
    id UUID PRIMARY KEY,
    created_at TIMESTAMP NOT NULL,
    deleted_at TIMESTAMP,
    account_id UUID NOT NULL,
    CONSTRAINT fk_account_logout_account FOREIGN KEY (account_id) REFERENCES account(id)
);

-- Apply the same defaults to existing tables without rewriting their rows.
ALTER TABLE account_logout
    ALTER COLUMN id SET DEFAULT gen_random_uuid(),
    ALTER COLUMN created_at SET DEFAULT NOW();

-- A logout flag is looked up and removed by account, not stored as a history.
CREATE UNIQUE INDEX IF NOT EXISTS uq_account_logout_account_id ON account_logout(account_id);
