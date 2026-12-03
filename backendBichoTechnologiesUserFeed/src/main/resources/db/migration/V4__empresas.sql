CREATE TABLE empresa (
    id uuid PRIMARY KEY,
    nombre varchar(160) NOT NULL,
    activa boolean NOT NULL DEFAULT true,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    version bigint NOT NULL DEFAULT 0,
    CHECK (length(trim(nombre)) > 0)
);
CREATE INDEX empresa_nombre_idx ON empresa (nombre, id);
