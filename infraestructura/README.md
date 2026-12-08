# Despliegue de Bicho en EC2

| Ambiente | Jenkinsfile | Credencial Jenkins | Frontend en EC2 | PostgreSQL interno |
| --- | --- | --- | --- | --- |
| Test | `infraestructura/test/Jenkinsfile` | `bicho-env-test` | `127.0.0.1:3302` | `investigaciones_test`, volumen `bicho-test_pgdata` |
| Prod | `infraestructura/prod/Jenkinsfile` | `bicho-env-prod` | `127.0.0.1:5181` | `investigaciones_prod`, volumen `bicho-prod_pgdata` |

## Jenkins y HTTPS

1. Crea un job por ambiente. Configura el repositorio, la rama `test` o `prod` y la ruta de su Jenkinsfile. Asigna la etiqueta `bicho-ec2` al agente que apunta al Docker de EC2 y que tiene Docker Compose con soporte para `up --wait`.
2. Usa los archivos `.env.test` y `.env.prod` de la raíz. Contienen credenciales distintas y están excluidos de Git. Guarda la contraseña inicial de administrador de cada archivo en tu gestor de contraseñas y elimina su comentario antes de subir cada archivo a Jenkins como **Secret file** con el ID de la tabla.
3. Configura el proxy HTTPS del host con un dominio por ambiente. Apunta el de test a `http://127.0.0.1:3302` y el de prod a `http://127.0.0.1:5181`. Si el proxy también es Nginx, establece `client_max_body_size 4m;` en sus sitios de Bicho para admitir las imágenes de catálogo de hasta 2 MB enviadas en JSON.
4. Los archivos arrancan con `http://localhost` y el puerto de cada ambiente. Para publicar, configura `BICHO_PUBLIC_ORIGIN` con el origen HTTPS correspondiente, sin barra final, y `BICHO_SECURE_COOKIES=true`. El frontend sirve Svelte y reenvía la API y OAuth a Spring por la red privada. Para Google, registra `https://TU_DOMINIO/login/oauth2/code/google` como URI de retorno del ambiente antes de habilitarlo.

El frontend de test conserva la red externa `integradora-net-test` y el de prod, `integradora-net`. Compose espera que esas redes ya existan en EC2. La API y PostgreSQL conservan redes privadas por ambiente.

Comprueba los puertos en EC2 antes del primer despliegue. Si alguno ya está ocupado, cambia `BICHO_FRONTEND_PORT` y el destino en el proxy.

```sh
ss -ltn '( sport = :3302 or sport = :5181 )'
```

## Credenciales y base de datos

- Cada archivo incluye una clave JWT y un hash Argon2id propios. Flyway usa el hash para crear la cuenta inicial y conserva la contraseña si la cuenta ya existe.
- PostgreSQL crea `api_user` en el primer arranque de cada volumen. Spring usa ese usuario para las operaciones de la aplicación y Flyway usa la cuenta migradora para crear tablas y aplicar cambios. Las bases y la API quedan sin puertos publicados en el host.
- Los despliegues construyen las imágenes y esperan a que cada servicio responda. Conservan los volúmenes. Si cambias una contraseña de PostgreSQL con un volumen existente, rota el rol en PostgreSQL y actualiza la credencial Jenkins correspondiente. Guarda copias de seguridad de ambos volúmenes antes de aplicar migraciones en producción.
- Los archivos de credenciales quedan fuera del repositorio. Docker inyecta sus valores como variables de entorno, visibles para quienes tienen acceso administrativo al motor Docker.
