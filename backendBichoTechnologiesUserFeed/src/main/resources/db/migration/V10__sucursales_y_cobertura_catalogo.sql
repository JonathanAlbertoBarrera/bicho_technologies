CREATE TABLE empresa_sucursal (
    id uuid PRIMARY KEY,
    empresa_id uuid NOT NULL REFERENCES empresa(id),
    nombre varchar(160) NOT NULL,
    pais varchar(80) NOT NULL,
    estado varchar(100) NOT NULL,
    direccion varchar(250),
    activa boolean NOT NULL DEFAULT true,
    UNIQUE (id, empresa_id)
);
CREATE UNIQUE INDEX empresa_sucursal_nombre_idx ON empresa_sucursal(empresa_id, lower(btrim(nombre)));

ALTER TABLE catalogo_empresa_cuenta ADD COLUMN sucursal_id uuid;
ALTER TABLE catalogo_empresa_cuenta ADD FOREIGN KEY (sucursal_id, empresa_id) REFERENCES empresa_sucursal(id, empresa_id);
ALTER TABLE catalogo_asignacion ADD UNIQUE (id, empresa_id);

CREATE TABLE catalogo_sucursal (
    id uuid PRIMARY KEY,
    asignacion_id uuid NOT NULL,
    empresa_id uuid NOT NULL,
    sucursal_id uuid NOT NULL,
    precio numeric(14,2) CHECK (precio >= 0),
    etiquetas_propias boolean NOT NULL DEFAULT false,
    activa boolean NOT NULL DEFAULT true,
    UNIQUE (asignacion_id, sucursal_id),
    UNIQUE (id, asignacion_id),
    FOREIGN KEY (sucursal_id, empresa_id) REFERENCES empresa_sucursal(id, empresa_id),
    FOREIGN KEY (asignacion_id, empresa_id) REFERENCES catalogo_asignacion(id, empresa_id)
);

CREATE TABLE catalogo_sucursal_etiqueta (
    cobertura_id uuid NOT NULL REFERENCES catalogo_sucursal(id),
    etiqueta varchar(48) NOT NULL,
    PRIMARY KEY (cobertura_id, etiqueta)
);

ALTER TABLE catalogo_precio_historial ADD COLUMN cobertura_id uuid;
ALTER TABLE catalogo_precio_historial ADD FOREIGN KEY (cobertura_id, asignacion_id) REFERENCES catalogo_sucursal(id, asignacion_id);
ALTER TABLE catalogo_precio_historial ADD CHECK (cobertura_id IS NULL OR asignacion_id IS NOT NULL);
CREATE INDEX catalogo_historial_sucursal_idx ON catalogo_precio_historial(cobertura_id, registrado DESC, id DESC);
