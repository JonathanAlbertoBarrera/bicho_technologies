# Despliegue de Bicho en EC2

| Ambiente | Jenkinsfile | Credencial Jenkins | Frontend en EC2 | PostgreSQL interno |
| --- | --- | --- | --- | --- |
| Test | `infraestructura/test/Jenkinsfile` | `bicho-env-test` | `https://bichotech.duckdns.org/test/` | `investigaciones_test`, volumen `bicho-test_pgdata` |
| Prod | `infraestructura/prod/Jenkinsfile` | `bicho-env-prod` | `https://bichotech.duckdns.org` | `investigaciones_prod`, volumen `bicho-prod_pgdata` |

## Jenkins y HTTPS

1. Crea un job por ambiente. Configura el repositorio, la rama `test` o `prod` y la ruta de su Jenkinsfile. Ambos pipelines usan `agent any`. El nodo que los ejecute necesita acceso al Docker de EC2 y Docker Compose con soporte para `up --wait`.
2. Sube los archivos `.env.test` y `.env.prod` de la raíz a Jenkins como **Secret file** con los ID de la tabla. Ya contienen los orígenes HTTPS y activan las cookies seguras. Las contraseñas iniciales están en `.env.admin-local`, que se guarda aparte y queda excluido de Git.
3. Conecta el contenedor del Nginx público a `integradora-net` e `integradora-net-test`. Declara ambas como redes externas en el Compose que administra el proxy para conservar esas conexiones al recrearlo. Los destinos se resuelven mediante los alias `bicho-frontend-prod` y `bicho-frontend-test`.
4. Verifica que `bichotech.duckdns.org` resuelva a EC2. Copia el [default.conf completo](nginx/default.conf) al directorio del Nginx público. Incluye los cuatro proxys de Taller y agrega Bicho bajo un único dominio. Si el certificado de Bicho aún no existe, instala primero el bloque de Bicho de puerto 80, conservando ambos bloques de Taller. Valida con `nginx -t` en el contenedor y recarga con `nginx -s reload`.
5. Emite el certificado desde el entorno de Certbot que comparte los volúmenes para `/var/www/certbot` y `/etc/letsencrypt`. Luego instala el archivo completo y vuelve a validar y recargar Nginx.

```sh
certbot certonly --webroot -w /var/www/certbot --cert-name bichotech.duckdns.org -d bichotech.duckdns.org
```

El Nginx del frontend sirve Svelte y reenvía la API y OAuth a Spring. Para Google registra `https://bichotech.duckdns.org/login/oauth2/code/google` para prod y `https://bichotech.duckdns.org/test/login/oauth2/code/google` para test. Test usa nombres de cookies propios y la ruta `/test/`. Los ambientes comparten origen porque usan el mismo dominio.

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
