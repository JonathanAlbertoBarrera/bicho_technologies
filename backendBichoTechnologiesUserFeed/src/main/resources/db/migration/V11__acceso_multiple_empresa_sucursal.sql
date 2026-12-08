CREATE TABLE catalogo_acceso_empresa (
    id uuid PRIMARY KEY,
    cuenta_id uuid NOT NULL REFERENCES app_account(id),
    empresa_id uuid NOT NULL REFERENCES empresa(id),
    sucursal_id uuid,
    FOREIGN KEY (sucursal_id, empresa_id) REFERENCES empresa_sucursal(id, empresa_id),
    UNIQUE NULLS NOT DISTINCT (cuenta_id, empresa_id, sucursal_id)
);

INSERT INTO catalogo_acceso_empresa (id, cuenta_id, empresa_id, sucursal_id)
SELECT gen_random_uuid(), cuenta_id, empresa_id, sucursal_id FROM catalogo_empresa_cuenta;
