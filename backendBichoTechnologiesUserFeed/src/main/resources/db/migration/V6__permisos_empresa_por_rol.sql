-- Any previously created names were catalog entries without authorization semantics.
-- The rollout enables these new capabilities only for the administrator.
DELETE FROM app_role_permission
WHERE role_name <> 'USER_ADMINISTRADORJ'
  AND permission_name IN ('EMPRESA_LISTAR', 'EMPRESA_CONSULTAR', 'EMPRESA_CREAR',
                          'EMPRESA_EDITAR', 'EMPRESA_CAMBIAR_ESTATUS');

INSERT INTO app_role_permission (role_name, permission_name) VALUES
    ('USER_ADMINISTRADORJ', 'EMPRESA_LISTAR'),
    ('USER_ADMINISTRADORJ', 'EMPRESA_CONSULTAR'),
    ('USER_ADMINISTRADORJ', 'EMPRESA_CREAR'),
    ('USER_ADMINISTRADORJ', 'EMPRESA_EDITAR'),
    ('USER_ADMINISTRADORJ', 'EMPRESA_CAMBIAR_ESTATUS')
ON CONFLICT DO NOTHING;
