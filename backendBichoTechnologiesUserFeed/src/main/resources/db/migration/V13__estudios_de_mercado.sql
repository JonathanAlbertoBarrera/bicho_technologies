CREATE TABLE estudio_mercado (
    id uuid PRIMARY KEY,
    titulo varchar(160) NOT NULL,
    descripcion varchar(2000) NOT NULL,
    creador_id uuid NOT NULL REFERENCES app_account(id),
    creado timestamptz NOT NULL,
    activo boolean NOT NULL,
    cuestionario jsonb NOT NULL
);

CREATE TABLE estudio_sucursal (
    estudio_id uuid NOT NULL REFERENCES estudio_mercado(id),
    sucursal_id uuid NOT NULL REFERENCES empresa_sucursal(id),
    PRIMARY KEY (estudio_id, sucursal_id)
);
CREATE INDEX estudio_sucursal_por_sucursal ON estudio_sucursal(sucursal_id, estudio_id);

CREATE TABLE estudio_respuesta (
    id uuid PRIMARY KEY,
    estudio_id uuid NOT NULL,
    sucursal_id uuid NOT NULL,
    cuenta_id uuid NOT NULL REFERENCES app_account(id),
    creada timestamptz NOT NULL,
    valores jsonb NOT NULL,
    FOREIGN KEY (estudio_id, sucursal_id) REFERENCES estudio_sucursal(estudio_id, sucursal_id),
    UNIQUE (estudio_id, sucursal_id, cuenta_id)
);

INSERT INTO app_permission (name) VALUES
    ('sidebar.estudios'), ('ESTUDIO_GESTIONAR'), ('ESTUDIO_RESULTADOS_EMPRESA'), ('ESTUDIO_RESPONDER');

INSERT INTO app_role_permission (role_name, permission_name) VALUES
    ('USER_ADMINISTRADORJ', 'sidebar.estudios'), ('USER_ADMINISTRADORJ', 'ESTUDIO_GESTIONAR'),
    ('USER_DATOS_EMPLEADO', 'sidebar.estudios'), ('USER_DATOS_EMPLEADO', 'ESTUDIO_GESTIONAR'),
    ('USER_EMPRESA', 'sidebar.estudios'), ('USER_EMPRESA', 'ESTUDIO_RESULTADOS_EMPRESA'),
    ('USER_ENCUESTADO', 'sidebar.estudios'), ('USER_ENCUESTADO', 'ESTUDIO_RESPONDER');
