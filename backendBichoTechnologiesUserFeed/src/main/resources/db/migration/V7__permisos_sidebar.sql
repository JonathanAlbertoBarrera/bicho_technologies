INSERT INTO app_permission (name) VALUES ('sidebar.empresa'), ('sidebar.gestionpermisos')
ON CONFLICT (name) DO NOTHING;

INSERT INTO app_role_permission (role_name, permission_name)
SELECT role_name, 'sidebar.empresa'
FROM app_role_permission
WHERE permission_name IN ('EMPRESA_LISTAR', 'EMPRESA_CONSULTAR', 'EMPRESA_CREAR',
                          'EMPRESA_EDITAR', 'EMPRESA_CAMBIAR_ESTATUS')
UNION
SELECT role_name, 'sidebar.gestionpermisos'
FROM app_role_permission
WHERE permission_name = 'GESTIONAR_IDENTIDAD'
ON CONFLICT DO NOTHING;
