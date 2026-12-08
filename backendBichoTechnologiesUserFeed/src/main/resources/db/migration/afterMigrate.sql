REVOKE ALL ON TABLE flyway_schema_history FROM "${runtimeuser}";

-- Assign the administrative role only to an account created by this bootstrap.
WITH nueva_cuenta AS (
    INSERT INTO app_account (id, email, password_hash)
    SELECT gen_random_uuid(), lower(trim('${adminemail}')), '${adminhash}'
    WHERE '${adminhash}' <> ''
    ON CONFLICT (email) DO NOTHING
    RETURNING id
)
INSERT INTO app_account_role (account_id, role_name)
SELECT id, 'USER_ADMINISTRADORJ' FROM nueva_cuenta;
