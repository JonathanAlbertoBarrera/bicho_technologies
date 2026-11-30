# Bicho en local con CMD

Solo PostgreSQL corre en Docker. Spring y Svelte corren en Windows.

## 1. Crear la base

```cmd
docker run -d --name investigaciones-postgres -p 5732:5432 -e POSTGRES_DB=investigaciones_database -e POSTGRES_PASSWORD=postgres -v investigaciones_pgdata:/var/lib/postgresql/data postgres:17-alpine
docker exec -it investigaciones-postgres psql -U postgres -d investigaciones_database
```

El usuario inicial es `postgres` y la contraseña local es `postgres`. Docker publica ese puerto en las interfaces del host. La aplicación conecta por `localhost:5732`.

Para reutilizar los datos con otro contenedor, detén el anterior y vuelve a usar `-v investigaciones_pgdata:/var/lib/postgresql/data` con PostgreSQL 17. Conserva el volumen. La base, cuentas y contraseñas del volumen existente se mantienen.

## 2. Crear el usuario de conexión y dar permisos

En psql crea el usuario api_user. El comando \password pide la contraseña que elijas.

```sql
CREATE ROLE api_user LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION;
\password api_user
REVOKE ALL ON DATABASE investigaciones_database FROM PUBLIC;
GRANT CONNECT ON DATABASE investigaciones_database TO api_user;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO api_user;
ALTER DEFAULT PRIVILEGES FOR ROLE postgres IN SCHEMA public
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO api_user;
\q
```

## 3. Arrancar el proyecto

En `src/main/resources/application.properties`, usa los valores del usuario que acabas de crear:

```properties
spring.datasource.url=jdbc:postgresql://localhost:5732/investigaciones_database
spring.datasource.username=api_user
spring.datasource.password=TU_CONTRASEÑA
```

Desde la carpeta del backend, en CMD:

```cmd
mvnw.cmd clean spring-boot:run
```

Flyway usa `postgres` para crear las tablas y la cuenta administrativa de Bicho. El hash Argon2id de la contraseña local está en el properties privado. El correo es `barrerajonathan866@gmail.com`. Si la cuenta ya existe, Flyway conserva su contraseña. La API conecta con el usuario restringido que creaste. El historial de Flyway queda reservado a `postgres`.

Desde la carpeta del frontend, ejecuta `npm run dev` y entra a `http://localhost:5173/?acceso`. Google y correo están deshabilitados en la configuración local. `application.properties.example` es una plantilla para checkouts nuevos.
