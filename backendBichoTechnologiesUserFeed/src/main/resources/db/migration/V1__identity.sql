CREATE TABLE app_account (
    id uuid PRIMARY KEY,
    email varchar(254) NOT NULL UNIQUE,
    password_hash text,
    google_subject varchar(255) UNIQUE,
    role varchar(20) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER', 'ADMIN')),
    enabled boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CHECK (password_hash IS NOT NULL OR google_subject IS NOT NULL)
);

CREATE TABLE auth_session (
    id uuid PRIMARY KEY,
    account_id uuid NOT NULL REFERENCES app_account(id) ON DELETE CASCADE,
    refresh_hash char(64) NOT NULL,
    expires_at timestamptz NOT NULL
);
CREATE INDEX auth_session_account ON auth_session(account_id);
CREATE INDEX auth_session_expiry ON auth_session(expires_at);

CREATE TABLE auth_password_reset (
    account_id uuid PRIMARY KEY REFERENCES app_account(id) ON DELETE CASCADE,
    token_hash char(64) NOT NULL UNIQUE,
    expires_at timestamptz NOT NULL
);
