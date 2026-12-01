-- Los permisos CRUD iniciales se conceden manualmente en PostgreSQL.
REVOKE ALL ON TABLE flyway_schema_history FROM "${runtimeuser}";

-- Solo se crea la cuenta si existe un hash configurado. Las cuentas existentes se conservan.
INSERT INTO app_account (id, email, password_hash, role)
SELECT gen_random_uuid(), lower(trim('${adminemail}')), '${adminhash}', 'USER_ADMINISTRADORJ'
WHERE '${adminhash}' <> ''
ON CONFLICT (email) DO NOTHING;
