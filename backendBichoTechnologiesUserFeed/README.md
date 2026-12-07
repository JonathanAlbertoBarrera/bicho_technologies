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

Desde la carpeta del frontend, ejecuta `npm run dev` y entra a `http://localhost:5173/acceso`. Google y correo están deshabilitados en la configuración local. `application.properties.example` es una plantilla para checkouts nuevos.

## Empresas y autorización

- V3 conserva el rol anterior de cada cuenta y lo copia a la relación multirrol. El administrador selecciona uno o más roles por cuenta. El backend calcula la unión de los permisos de los roles al autenticar cada solicitud.
- V4 crea la tabla de empresas. V5 instala el catálogo de permisos de este módulo y V6 aplica la asignación inicial por rol. Cada módulo nuevo puede incorporar su catálogo y sus asignaciones en sus propias migraciones.
- Los cinco permisos se asignan inicialmente a USER_ADMINISTRADORJ. Para delegar operaciones, crea un rol o selecciona un rol existente en el panel y asigna únicamente los permisos que correspondan. El permiso de administración de identidad se mantiene separado.

| Permiso | Operación |
| --- | --- |
| EMPRESA_LISTAR | GET /api/empresas con paginación y filtro por estatus |
| EMPRESA_CONSULTAR | GET /api/empresas/{id} |
| EMPRESA_CREAR | POST /api/empresas |
| EMPRESA_EDITAR | PUT /api/empresas/{id} |
| EMPRESA_CAMBIAR_ESTATUS | PATCH /api/empresas/{id}/estatus |

Las empresas se desactivan y pueden reactivarse. El estatus, el nombre y la identidad del registro son independientes. Los permisos de este módulo son de administración global. Cuando una operación futura necesite datos de una empresa específica, su endpoint comprobará su propio permiso y la relación del usuario con esa empresa. El permiso de listado global no forma parte de esa comprobación.

## Productos y servicios

Flyway V9 crea el catálogo, las asignaciones, las etiquetas y el historial. El
administrador y el rol de datos de empleado gestionan el catálogo y las
asignaciones. Para una cuenta con rol Empresa, el administrador abre
**Gestión de permisos → Usuarios**, asigna el rol Empresa y selecciona las
empresas completas o las sucursales específicas. La cuenta puede consultar el catálogo y gestionar sus propios precios
y etiquetas. Si registra un artículo, se vincula automáticamente a su empresa.

La configuración local guarda imágenes PNG/JPG en PostgreSQL. Para que las
nuevas cargas vayan a S3, configura en `application.properties`:

```properties
bicho.catalogo.imagenes.proveedor=s3
bicho.catalogo.imagenes.bucket=NOMBRE_DEL_BUCKET
bicho.catalogo.imagenes.region=REGION_DEL_BUCKET
```

Usa un bucket privado y el rol IAM de la instancia EC2 con acceso
`s3:GetObject`, `s3:PutObject` y `s3:DeleteObject` al prefijo `catalogo/*`.
La API sirve las imágenes con la sesión del usuario. Al cambiar de proveedor,
las imágenes anteriores se siguen leyendo desde su ubicación registrada.

### Sucursales y cobertura

Flyway V10 agrega sucursales y cobertura del catálogo. Al crear una empresa desde el panel,
registra también su primera sucursal. Abre **Empresas y sucursales →
Sucursales** desde la fila correspondiente para registrar otras. El país y el estado son requeridos
y la dirección es opcional. Una sucursal registrada con el nombre de su empresa
recibe el sufijo ` - sucursal 1` o el siguiente número disponible.

Al crear o gestionar una cuenta empresarial, puedes asignar varias empresas
completas o seleccionar sucursales de una o más empresas. La cuenta cambia de
contexto desde Productos y servicios y solo administra el contexto asignado. Las asignaciones conservan su precio y etiquetas de empresa.
En cada sucursal puedes heredarlos o definir valores propios. Las sucursales
nuevas se incorporan a los artículos existentes desde **Asignaciones**.

Flyway V11 migra los vínculos anteriores a los accesos múltiples. El alta del catálogo permite asignar ahora o después. Si asignas ahora, cada
empresa seleccionada requiere al menos una sucursal activa.

El alta administrativa de usuarios genera la contraseña en el servidor. Con
`bicho.auth.entrega-credencial-correo=false` se muestra una vez al administrador.
Al activar esa opción y configurar SMTP y `bicho.auth.mail-from`, se intenta
entregar por correo. Si la entrega falla, la contraseña se muestra al
administrador para que pueda entregarla.
