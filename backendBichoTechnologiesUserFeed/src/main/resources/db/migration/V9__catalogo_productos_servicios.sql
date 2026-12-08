CREATE TABLE catalogo_empresa_cuenta (
    cuenta_id uuid PRIMARY KEY REFERENCES app_account(id),
    empresa_id uuid NOT NULL REFERENCES empresa(id)
);

CREATE TABLE catalogo_articulo (
    id uuid PRIMARY KEY,
    nombre varchar(160) NOT NULL CHECK (btrim(nombre) <> ''),
    tipo varchar(10) NOT NULL CHECK (tipo IN ('PRODUCTO', 'SERVICIO')),
    descripcion varchar(2000) NOT NULL,
    precio numeric(14,2) NOT NULL CHECK (precio >= 0),
    activo boolean NOT NULL,
    creado timestamptz NOT NULL,
    imagen_id uuid
);
CREATE UNIQUE INDEX catalogo_nombre_unico_idx ON catalogo_articulo (lower(btrim(nombre)));
CREATE INDEX catalogo_articulo_creado_idx ON catalogo_articulo (creado DESC, id DESC);

CREATE TABLE catalogo_imagen (
    id uuid PRIMARY KEY,
    mime varchar(32) NOT NULL,
    contenido bytea,
    bucket varchar(255),
    region varchar(50),
    CHECK ((contenido IS NOT NULL AND bucket IS NULL AND region IS NULL)
        OR (contenido IS NULL AND bucket IS NOT NULL AND region IS NOT NULL))
);

CREATE TABLE catalogo_etiqueta (
    articulo_id uuid NOT NULL REFERENCES catalogo_articulo(id),
    etiqueta varchar(48) NOT NULL,
    PRIMARY KEY (articulo_id, etiqueta)
);
CREATE INDEX catalogo_etiqueta_busqueda_idx ON catalogo_etiqueta(etiqueta);

CREATE TABLE catalogo_asignacion (
    id uuid PRIMARY KEY,
    articulo_id uuid NOT NULL REFERENCES catalogo_articulo(id),
    empresa_id uuid NOT NULL REFERENCES empresa(id),
    precio numeric(14,2) NOT NULL CHECK (precio >= 0),
    activa boolean NOT NULL,
    UNIQUE (articulo_id, empresa_id),
    UNIQUE (id, articulo_id)
);
CREATE INDEX catalogo_asignacion_empresa_idx ON catalogo_asignacion(empresa_id);

CREATE TABLE catalogo_asignacion_etiqueta (
    asignacion_id uuid NOT NULL REFERENCES catalogo_asignacion(id),
    etiqueta varchar(48) NOT NULL,
    PRIMARY KEY (asignacion_id, etiqueta)
);

CREATE TABLE catalogo_precio_historial (
    id uuid PRIMARY KEY,
    articulo_id uuid NOT NULL REFERENCES catalogo_articulo(id),
    asignacion_id uuid,
    cuenta_id uuid NOT NULL REFERENCES app_account(id),
    precio numeric(14,2) NOT NULL CHECK (precio >= 0),
    registrado timestamptz NOT NULL,
    FOREIGN KEY (asignacion_id, articulo_id) REFERENCES catalogo_asignacion(id, articulo_id)
);
CREATE INDEX catalogo_historial_idx ON catalogo_precio_historial(articulo_id, asignacion_id, registrado DESC, id DESC);

INSERT INTO app_permission(name) VALUES ('sidebar.catalogo'), ('CATALOGO_GESTIONAR'), ('CATALOGO_EMPRESA')
ON CONFLICT DO NOTHING;
INSERT INTO app_role_permission(role_name, permission_name) VALUES
    ('USER_ADMINISTRADORJ', 'sidebar.catalogo'), ('USER_ADMINISTRADORJ', 'CATALOGO_GESTIONAR'),
    ('USER_DATOS_EMPLEADO', 'sidebar.catalogo'), ('USER_DATOS_EMPLEADO', 'CATALOGO_GESTIONAR'),
    ('USER_EMPRESA', 'sidebar.catalogo'), ('USER_EMPRESA', 'CATALOGO_EMPRESA')
ON CONFLICT DO NOTHING;
