CREATE TABLE app_account_role (
    account_id uuid NOT NULL REFERENCES app_account(id),
    role_name varchar(60) NOT NULL REFERENCES app_role(name),
    PRIMARY KEY (account_id, role_name)
);
CREATE INDEX app_account_role_by_role ON app_account_role(role_name);
INSERT INTO app_account_role (account_id, role_name) SELECT id, role FROM app_account;
ALTER TABLE app_account DROP COLUMN role;
