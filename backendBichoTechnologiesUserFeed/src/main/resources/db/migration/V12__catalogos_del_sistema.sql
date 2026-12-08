CREATE TABLE catalogo_sistema (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    grupo varchar(30) NOT NULL CHECK (grupo IN ('tipo_establecimiento', 'tipo_pregunta')),
    nombre varchar(100) NOT NULL,
    formato varchar(30),
    activo boolean NOT NULL DEFAULT true,
    version bigint NOT NULL DEFAULT 0,
    CHECK ((grupo = 'tipo_establecimiento' AND formato IS NULL) OR
           (grupo = 'tipo_pregunta' AND formato IS NOT NULL AND
            formato IN ('SELECCION_UNICA', 'SELECCION_MULTIPLE', 'TEXTO', 'NUMERO', 'PRECIO')))
);
CREATE UNIQUE INDEX ux_catalogo_sistema_nombre ON catalogo_sistema (grupo, lower(nombre));
ALTER TABLE empresa ADD COLUMN tipo_establecimiento_id uuid REFERENCES catalogo_sistema(id);

INSERT INTO catalogo_sistema (grupo, nombre, formato) VALUES
    ('tipo_establecimiento', 'Tienda', NULL),
    ('tipo_establecimiento', 'Gimnasio', NULL),
    ('tipo_establecimiento', 'Restaurante', NULL),
    ('tipo_establecimiento', 'Hotel', NULL),
    ('tipo_establecimiento', 'Salón de eventos', NULL),
    ('tipo_pregunta', 'Selección única', 'SELECCION_UNICA'),
    ('tipo_pregunta', 'Selección múltiple', 'SELECCION_MULTIPLE'),
    ('tipo_pregunta', 'Abierta de texto', 'TEXTO'),
    ('tipo_pregunta', 'Abierta numérica', 'NUMERO'),
    ('tipo_pregunta', 'Abierta de precio', 'PRECIO');

INSERT INTO app_permission (name) VALUES
    ('sidebar.catalogossistema'), ('CATALOGOS_SISTEMA_LISTAR'), ('CATALOGOS_SISTEMA_CREAR'),
    ('CATALOGOS_SISTEMA_EDITAR'), ('CATALOGOS_SISTEMA_CAMBIAR_ESTATUS');
INSERT INTO app_role_permission (role_name, permission_name)
SELECT 'USER_ADMINISTRADORJ', name FROM app_permission
WHERE name IN ('sidebar.catalogossistema', 'CATALOGOS_SISTEMA_LISTAR', 'CATALOGOS_SISTEMA_CREAR',
               'CATALOGOS_SISTEMA_EDITAR', 'CATALOGOS_SISTEMA_CAMBIAR_ESTATUS');
