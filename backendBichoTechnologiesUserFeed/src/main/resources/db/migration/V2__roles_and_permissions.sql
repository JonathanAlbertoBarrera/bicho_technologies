CREATE TABLE app_role (name varchar(60) PRIMARY KEY);
CREATE TABLE app_permission (name varchar(80) PRIMARY KEY);
CREATE TABLE app_role_permission (
    role_name varchar(60) REFERENCES app_role(name) ON DELETE CASCADE,
    permission_name varchar(80) REFERENCES app_permission(name) ON DELETE CASCADE,
    PRIMARY KEY (role_name, permission_name)
);
INSERT INTO app_role(name) VALUES ('USER_ADMINISTRADORJ'), ('USER_ENCUESTADO'), ('USER_EMPRESA'), ('USER_DATOS_EMPLEADO');
INSERT INTO app_permission(name) VALUES ('GESTIONAR_IDENTIDAD');
INSERT INTO app_role_permission VALUES ('USER_ADMINISTRADORJ', 'GESTIONAR_IDENTIDAD');
ALTER TABLE app_account DROP CONSTRAINT app_account_role_check;
ALTER TABLE app_account ALTER COLUMN role DROP DEFAULT;
ALTER TABLE app_account ALTER COLUMN role TYPE varchar(60);
UPDATE app_account SET role = CASE role WHEN 'ADMIN' THEN 'USER_ADMINISTRADORJ' ELSE 'USER_ENCUESTADO' END;
ALTER TABLE app_account ADD CONSTRAINT fk_account_role FOREIGN KEY(role) REFERENCES app_role(name);
