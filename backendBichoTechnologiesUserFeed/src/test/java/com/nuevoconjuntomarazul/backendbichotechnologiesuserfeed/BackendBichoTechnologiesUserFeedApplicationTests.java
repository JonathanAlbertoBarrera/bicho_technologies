package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import tools.jackson.databind.ObjectMapper;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "bicho.auth.google-client-id=", "bicho.auth.google-client-secret=",
        "bicho.auth.recovery-enabled=true", "bicho.auth.mail-from=test@example.test", "spring.mail.host=localhost", "bicho.auth.secure-cookies=false",
        "bicho.auth.public-origin=http://localhost:5173", "spring.flyway.enabled=true",
        "bicho.bootstrap.admin-email=admin@example.test"
})
@ActiveProfiles("integration")
@EnabledIfEnvironmentVariable(named = "BICHO_RUN_INTEGRATION", matches = "true")
class BackendBichoTechnologiesUserFeedApplicationTests {
    private static final String PASSWORD = "Correct-horse-test-only!";
    private static final String NEW_PASSWORD = "New-correct-horse-test-only!";
    @LocalServerPort int port;
    private final ObjectMapper json = new ObjectMapper();
    @org.springframework.test.context.DynamicPropertySource
    static void bootstrap(org.springframework.test.context.DynamicPropertyRegistry properties) {
        var encoder = new org.springframework.security.crypto.argon2.Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);
        String hash = encoder.encode("IntegrationOnly!");
        properties.add("bicho.bootstrap.admin-password-hash", () -> hash);
    }

    @Autowired Mailbox mailbox;
    @Autowired javax.sql.DataSource dataSource;

    @Test
    void runtimeDatabaseAccountCannotCreateTablesOrReadMigrationHistory() throws Exception {
        try (var connection = dataSource.getConnection(); var statement = connection.createStatement()) {
            assertEquals("42501", assertThrows(java.sql.SQLException.class,
                    () -> statement.execute("create table public.unexpected_ddl (id integer)")).getSQLState());
            assertEquals("42501", assertThrows(java.sql.SQLException.class,
                    () -> statement.executeQuery("select version from public.flyway_schema_history")).getSQLState());
        }
    }

    @Test
    void registerLoginRotateAndRevoke() throws Exception {
        var user = new Browser();
        String email = address();
        assertEquals(401, user.get("/api/users/me").statusCode());
        assertEquals(403, user.request("/api/auth/register", credentials(email, PASSWORD), false).statusCode());
        assertEquals(200, user.post("register", credentials(email, PASSWORD)).statusCode());
        assertEquals(200, user.post("register", credentials(email, NEW_PASSWORD)).statusCode());
        assertEquals(401, user.post("login", credentials(email, NEW_PASSWORD)).statusCode());
        var login = user.post("login", credentials(email, PASSWORD));
        assertEquals(200, login.statusCode());
        assertTrue(login.headers().allValues("set-cookie").stream().anyMatch(h -> h.contains("HttpOnly") && h.contains("SameSite=Lax")));
        assertTrue(user.get("/api/users/me").body().contains(email));
        var old = user.cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("BICHO-REFRESH")).findFirst().orElseThrow().getValue();
        assertEquals(200, user.post("refresh", null).statusCode());
        var rotated = user.cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("BICHO-REFRESH")).findFirst().orElseThrow().getValue();
        assertNotEquals(old, rotated);
        assertEquals(200, user.post("logout", null).statusCode());
        assertEquals(401, user.get("/api/users/me").statusCode());
        assertEquals(401, user.post("refresh", null).statusCode());
    }

    @Test
    void administratorManagesIdentityAndOwnershipApplies() throws Exception {
        String email = address();
        var user = registered(email);
        var second = registered(address());
        var own = json.readTree(user.get("/api/users/me").body()).path("data").path("id").asText();
        var other = json.readTree(second.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(200, user.get("/api/users/" + own).statusCode());
        assertEquals(403, user.get("/api/users/" + other).statusCode());
        assertEquals(403, user.get("/api/admin/users").statusCode());
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        assertEquals(200, admin.get("/api/users/" + other).statusCode());
        String role = "USER_TEST_" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        String permission = "VER_TEST_" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        assertEquals(201, admin.write("/api/admin/roles", "POST", "{\"name\":\"" + role + "\"}").statusCode());
        assertEquals(201, admin.write("/api/admin/permissions", "POST", "{\"name\":\"" + permission + "\"}").statusCode());
        assertEquals(200, admin.write("/api/admin/roles/" + role, "PUT", "{\"permissions\":[\"" + permission + "\"]}").statusCode());
        assertEquals(200, admin.write("/api/admin/users/" + own, "PUT", "{\"roles\":[\"" + role + "\",\"USER_ENCUESTADO\"],\"enabled\":true}").statusCode());
        assertTrue(user.get("/api/users/me").body().contains(permission));
        String creadoEmail = address();
        var alta = admin.write("/api/admin/users", "POST",
                "{\"email\":\"" + creadoEmail + "\",\"roles\":[\"USER_ENCUESTADO\"]}");
        assertEquals(201, alta.statusCode(), alta.body());
        assertEquals("no-store", alta.headers().firstValue("cache-control").orElseThrow());
        String password = json.readTree(alta.body()).path("data").path("password").asText();
        assertTrue(password.length() >= 20);
        assertEquals(200, new Browser().post("login", credentials(creadoEmail, password)).statusCode());
        assertEquals(200, admin.write("/api/admin/users/" + own, "PUT", "{\"roles\":[\"" + role + "\"],\"enabled\":false}").statusCode());
        assertEquals(401, user.get("/api/users/me").statusCode());
    }

    @Test
    void companyPermissionsAreIndependentAndCanComeFromDifferentRoles() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        var company = admin.write("/api/empresas", "POST", "{\"nombre\":\"Empresa de prueba\"}");
        assertEquals(201, company.statusCode());
        String path = "/api/empresas/" + json.readTree(company.body()).path("data").path("id").asText();
        assertEquals(200, admin.get("/api/empresas").statusCode());

        var worker = registered(address());
        String account = json.readTree(worker.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(403, worker.get(path).statusCode());
        assertEquals(403, worker.get("/api/empresas").statusCode());
        assertEquals(403, worker.write("/api/empresas", "POST", "{\"nombre\":\"Bloqueada\"}").statusCode());
        assertEquals(403, worker.write(path, "PUT", "{\"nombre\":\"Bloqueada\"}").statusCode());
        assertEquals(403, worker.write(path + "/estatus", "PATCH", "{\"activa\":false}").statusCode());

        String consulta = "USER_CONSULTA_" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        String edicion = "USER_EDICION_" + UUID.randomUUID().toString().replace("-", "").toUpperCase();
        assertEquals(201, admin.write("/api/admin/roles", "POST", "{\"name\":\"" + consulta + "\"}").statusCode());
        assertEquals(201, admin.write("/api/admin/roles", "POST", "{\"name\":\"" + edicion + "\"}").statusCode());
        assertEquals(200, admin.write("/api/admin/roles/" + consulta, "PUT",
                "{\"permissions\":[\"EMPRESA_CONSULTAR\"]}").statusCode());
        assertEquals(200, admin.write("/api/admin/roles/" + edicion, "PUT",
                "{\"permissions\":[\"EMPRESA_EDITAR\",\"EMPRESA_CAMBIAR_ESTATUS\"]}").statusCode());
        assertEquals(200, admin.write("/api/admin/users/" + account, "PUT",
                "{\"roles\":[\"" + consulta + "\",\"" + edicion + "\"],\"enabled\":true}").statusCode());

        assertEquals(200, worker.get(path).statusCode());
        assertEquals(403, worker.get("/api/empresas").statusCode());
        assertEquals(403, worker.write("/api/empresas", "POST", "{\"nombre\":\"Bloqueada\"}").statusCode());
        assertEquals(200, worker.write(path, "PUT", "{\"nombre\":\"Nombre actualizado\"}").statusCode());
        assertEquals(200, worker.write(path + "/estatus", "PATCH", "{\"activa\":false}").statusCode());
        assertTrue(admin.get("/api/empresas?activa=false").body().contains("Nombre actualizado"));
        assertEquals(403, admin.write(path, "DELETE", null).statusCode());
        assertEquals(200, admin.get(path).statusCode());
        assertEquals(200, admin.write(path + "/estatus", "PATCH", "{\"activa\":true}").statusCode());
    }

    @Test
    void catalogoAislaEmpresasYRegistraPrecios() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        String correo = address();
        var empresa = registered(correo);
        String cuentaId = json.readTree(empresa.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(403, empresa.get("/api/catalogo").statusCode());
        assertEquals(200, admin.write("/api/admin/users/" + cuentaId, "PUT",
                "{\"roles\":[\"USER_EMPRESA\"],\"enabled\":true}").statusCode());
        String referencia = UUID.randomUUID().toString();
        String propia = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"Empresa propia del catálogo " + referencia + "\"}"), 201);
        String otra = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"Otra empresa del catálogo " + referencia + "\"}"), 201);
        String producto = "{\"nombre\":\"Cola del catálogo " + referencia + "\",\"tipo\":\"PRODUCTO\",\"descripcion\":\"Lata\",\"precio\":25.50,\"etiquetas\":[\"Refrescos\"]}";
        var sinVinculo = empresa.write("/api/catalogo", "POST", producto);
        assertEquals(403, sinVinculo.statusCode(), sinVinculo.body());
        assertEquals(200, admin.write("/api/admin/catalogo/vinculo", "PUT",
                "{\"correo\":\"" + correo + "\",\"empresaId\":\"" + propia + "\"}").statusCode());
        assertEquals(400, empresa.write("/api/catalogo", "POST", producto).statusCode());
        String sucursal = crearSucursal(admin, propia, "Centro");
        String cobertura = "{\"sucursalId\":\"" + sucursal + "\",\"activa\":true}";
        String asignacion = "{\"empresaId\":\"" + propia + "\",\"precio\":25.50,\"sucursales\":[" + cobertura + "]}";
        String articulo = "/api/catalogo/" + id(empresa.write("/api/catalogo", "POST",
                agregarCampo(producto, "\"sucursales\":[" + cobertura + "]")), 201);
        assertEquals(409, admin.write("/api/catalogo", "POST", agregarCampo(producto.replace("Cola del catálogo", " COLA DEL CATÁLOGO"),
                "\"asignaciones\":[" + asignacion + "]")).statusCode());
        assertEquals(403, empresa.write(articulo, "PUT", producto).statusCode());
        assertEquals(403, empresa.write(articulo + "/estado", "PATCH", "{\"activo\":false}").statusCode());
        assertEquals(403, empresa.write(articulo + "/asignaciones", "PUT",
                "{\"empresaId\":\"" + otra + "\",\"precio\":20}").statusCode());
        assertEquals(200, empresa.write(articulo + "/asignaciones", "PUT",
                "{\"empresaId\":\"" + propia + "\",\"precio\":24,\"etiquetas\":[\"Temporada\"]}").statusCode());
        assertEquals(200, admin.write(articulo, "PUT", producto.replace("25.50", "28")).statusCode());
        assertEquals(2, json.readTree(empresa.get(articulo + "/precios").body()).path("data").path("items").size());
        assertEquals(2, json.readTree(empresa.get(articulo + "/precios?empresaId=" + propia).body()).path("data").path("items").size());
        assertEquals(403, empresa.get(articulo + "/precios?empresaId=" + otra).statusCode());
        var filtrados = empresa.get("/api/catalogo?empresaEtiqueta=" + propia + "&etiqueta=temporada");
        assertEquals(200, filtrados.statusCode(), filtrados.body());
        assertTrue(filtrados.body().contains(referencia));
        var png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(new java.awt.image.BufferedImage(3, 3, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", png);
        String foto = java.util.Base64.getEncoder().encodeToString(png.toByteArray());
        String servicio = "{\"nombre\":\"Entrega " + referencia + "\",\"tipo\":\"SERVICIO\",\"descripcion\":\"Entrega a domicilio\",\"precio\":12,\"imagen\":\"" + foto + "\"}";
        String servicioId = id(admin.write("/api/catalogo", "POST", agregarCampo(servicio, "\"asignaciones\":[" + asignacion + "]")), 201);
        var imagen = admin.client.send(admin.builder("/api/catalogo/" + servicioId + "/imagen").GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertEquals(200, imagen.statusCode());
        assertEquals("image/png", imagen.headers().firstValue("content-type").orElseThrow());
        assertArrayEquals(png.toByteArray(), imagen.body());
        assertTrue(empresa.get("/api/catalogo/etiquetas?empresaId=" + propia).body().contains("temporada"));
        assertFalse(empresa.get("/api/catalogo/etiquetas").body().contains("temporada"));
    }

    @Test
    void sucursalesAislanCoberturaYPreciosHeredados() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        String empresaNombre = "Mercado " + UUID.randomUUID();
        String empresaId = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"" + empresaNombre + "\"}"), 201);
        var branchResponse = admin.write("/api/empresas/" + empresaId + "/sucursales", "POST",
                "{\"nombre\":\"" + empresaNombre + "\",\"pais\":\"México\",\"estado\":\"Jalisco\"}");
        String propia = id(branchResponse, 201);
        assertTrue(branchResponse.body().contains(" - sucursal 1"));
        String otra = id(admin.write("/api/empresas/" + empresaId + "/sucursales", "POST",
                "{\"nombre\":\"Mercado norte\",\"pais\":\"México\",\"estado\":\"Jalisco\"}"), 201);
        String correo = address();
        var cuenta = registered(correo);
        String cuentaId = json.readTree(cuenta.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(200, admin.write("/api/admin/users/" + cuentaId, "PUT",
                "{\"roles\":[\"USER_EMPRESA\"],\"enabled\":true}").statusCode());
        assertEquals(200, admin.write("/api/admin/catalogo/vinculo", "PUT",
                "{\"correo\":\"" + correo + "\",\"empresaId\":\"" + empresaId + "\",\"sucursalId\":\"" + propia + "\"}").statusCode());
        String parent = "\"empresaId\":\"" + empresaId + "\",\"etiquetas\":[\"bebidas\"]";
        String articulo = "/api/catalogo/" + id(admin.write("/api/catalogo", "POST",
                "{\"nombre\":\"Producto sucursal " + UUID.randomUUID() + "\",\"tipo\":\"PRODUCTO\",\"descripcion\":\"Prueba\",\"precio\":50,"
                + "\"asignaciones\":[{" + parent + ",\"precio\":48,\"sucursales\":[{\"sucursalId\":\"" + propia + "\",\"activa\":true}]}]}"), 201);
        assertEquals(200, admin.write(articulo + "/asignaciones", "PUT", "{" + parent + ",\"precio\":46}").statusCode());
        assertEquals(403, cuenta.write(articulo + "/asignaciones", "PUT", "{" + parent + ",\"precio\":1}").statusCode());
        String branchPath = articulo + "/asignaciones/" + empresaId + "/sucursal";
        assertEquals(403, cuenta.write(branchPath, "PUT", "{\"sucursalId\":\"" + otra + "\",\"activa\":true,\"precio\":10}").statusCode());
        var ownUpdate = cuenta.write(branchPath, "PUT", "{\"sucursalId\":\"" + propia + "\",\"activa\":true,\"precio\":44,\"etiquetas\":[\"local\"]}");
        assertEquals(200, ownUpdate.statusCode(), ownUpdate.body());
        String precios = articulo + "/precios?empresaId=" + empresaId;
        assertEquals(403, cuenta.get(precios).statusCode());
        assertEquals(403, cuenta.get(precios + "&sucursalId=" + otra).statusCode());
        var history = cuenta.get(precios + "&sucursalId=" + propia);
        assertEquals(200, history.statusCode(), history.body());
        assertEquals(3, json.readTree(history.body()).path("data").path("items").size());
        assertEquals(2, json.readTree(admin.get(precios).body()).path("data").path("items").size());
        var locales = cuenta.get("/api/catalogo/etiquetas?empresaId=" + empresaId + "&sucursalId=" + propia);
        assertEquals(200, locales.statusCode(), locales.body());
        assertTrue(locales.body().contains("local"));
        assertFalse(locales.body().contains("bebidas"));
        var filtrados = cuenta.get("/api/catalogo?empresaEtiqueta=" + empresaId + "&sucursalEtiqueta=" + propia + "&etiqueta=local");
        assertEquals(200, filtrados.statusCode(), filtrados.body());
        assertEquals(1, json.readTree(filtrados.body()).path("data").path("items").size());
        var empresas = admin.get("/api/catalogo/empresas/pagina?nombre=" + empresaNombre.substring(8));
        assertEquals(200, empresas.statusCode(), empresas.body());
        assertEquals(1, json.readTree(empresas.body()).path("data").path("totalPages").asInt());
    }

    @Test
    void usuarioEmpresarialEligeContextoEntreVariasEmpresas() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        String empresaA = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"Comercio A " + UUID.randomUUID() + "\"}"), 201);
        String empresaB = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"Comercio B " + UUID.randomUUID() + "\"}"), 201);
        String sucursalA = crearSucursal(admin, empresaA, "Centro");
        String sucursalB = crearSucursal(admin, empresaB, "Norte");
        String email = address();
        var alta = admin.write("/api/admin/users", "POST", "{\"email\":\"" + email + "\",\"roles\":[\"USER_EMPRESA\"],\"empresas\":["
                + "{\"empresaId\":\"" + empresaA + "\",\"sucursalId\":\"" + sucursalA + "\"},"
                + "{\"empresaId\":\"" + empresaB + "\",\"sucursalId\":\"" + sucursalB + "\"}]}");
        assertEquals(201, alta.statusCode(), alta.body());
        String password = json.readTree(alta.body()).path("data").path("password").asText();
        var usuario = new Browser();
        assertEquals(200, usuario.post("login", credentials(email, password)).statusCode());
        var opciones = json.readTree(usuario.get("/api/catalogo/alcance").body()).path("data").path("contextos");
        assertEquals(2, opciones.size());
        var segundo = opciones.get(1);
        var elegido = json.readTree(usuario.get("/api/catalogo/alcance?contexto=" + segundo.path("id").asText()).body()).path("data");
        assertEquals(segundo.path("sucursal").path("id").asText(), elegido.path("sucursal").path("id").asText());
        assertEquals(403, usuario.get("/api/catalogo/alcance?contexto=" + UUID.randomUUID()).statusCode());
    }

    @Test
    void altaEmpresaIncluyeSucursalYCatalogoPermiteAsignarDespues() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        String nombre = "Cadena " + UUID.randomUUID();
        var sinEstado = admin.write("/api/empresas/alta", "POST",
                "{\"nombre\":\"" + nombre + "\",\"sucursal\":{\"pais\":\"México\"}}");
        assertEquals(400, sinEstado.statusCode(), sinEstado.body());
        String empresa = id(admin.write("/api/empresas/alta", "POST",
                "{\"nombre\":\"" + nombre + "\",\"sucursal\":{\"pais\":\"México\",\"estado\":\"Jalisco\"}}"), 201);
        var sucursales = admin.get("/api/empresas/" + empresa + "/sucursales");
        assertEquals(200, sucursales.statusCode(), sucursales.body());
        var sucursal = json.readTree(sucursales.body()).path("data").get(0);
        assertEquals(nombre + " - sucursal 1", sucursal.path("nombre").asText());
        String articulo = "{\"nombre\":\"Producto pendiente " + UUID.randomUUID() + "\",\"tipo\":\"PRODUCTO\",\"descripcion\":\"Prueba\",\"precio\":20}";
        assertEquals(400, admin.write("/api/catalogo", "POST", articulo).statusCode());
        String id = id(admin.write("/api/catalogo", "POST", agregarCampo(articulo, "\"asignarDespues\":true")), 201);
        assertEquals(0, json.readTree(admin.get("/api/catalogo/" + id + "/asignaciones").body()).path("data").size());
    }

    @Test
    void catalogosDelSistemaYAltaMultipleDeSucursales() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        var encuestado = registered(address());
        String establecimientos = "/api/catalogos-sistema/tipo_establecimiento";
        String preguntas = "/api/catalogos-sistema/tipo_pregunta";
        assertEquals(403, encuestado.get(establecimientos).statusCode());
        assertEquals(403, encuestado.get("/api/empresas/tipos-establecimiento").statusCode());
        var iniciales = json.readTree(admin.get("/api/empresas/tipos-establecimiento").body()).path("data");
        assertTrue(iniciales.toString().contains("Salón de eventos"));
        assertTrue(admin.get(preguntas).body().contains("SELECCION_MULTIPLE"));

        String giro = "Establecimiento " + UUID.randomUUID();
        String tipo = id(admin.write(establecimientos, "POST", "{\"nombre\":\"" + giro + "\"}"), 201);
        assertEquals(409, admin.write(establecimientos, "POST", "{\"nombre\":\"" + giro.toUpperCase(java.util.Locale.ROOT) + "\"}").statusCode());
        String formato = id(admin.write(preguntas, "POST", "{\"nombre\":\"" + giro + "\",\"formato\":\"PRECIO\"}"), 201);
        assertEquals(200, admin.write(preguntas + "/" + formato, "PUT",
                "{\"nombre\":\"" + giro + "\",\"formato\":\"NUMERO\"}").statusCode());
        assertEquals(404, admin.write(establecimientos + "/" + formato + "/estado", "PATCH", "{\"activo\":false}").statusCode());

        String nombre = "Cadena múltiple " + UUID.randomUUID();
        String alta = """
                {"nombre":"%s","tipoEstablecimientoId":"%s","sucursales":[
                  {"pais":"México","estado":"Jalisco"},
                  {"pais":"México","estado":"Colima"}
                ]}
                """.formatted(nombre, tipo);
        assertEquals(400, admin.write("/api/empresas/alta", "POST", alta.replace(tipo, formato)).statusCode());
        String empresa = id(admin.write("/api/empresas/alta", "POST", alta), 201);
        assertEquals(200, admin.write(establecimientos + "/" + tipo + "/estado", "PATCH", "{\"activo\":false}").statusCode());
        assertFalse(admin.get("/api/empresas/tipos-establecimiento").body().contains(tipo));
        assertEquals(400, admin.write("/api/empresas/alta", "POST", alta).statusCode());

        var sucursales = json.readTree(admin.get("/api/empresas/" + empresa + "/sucursales").body()).path("data");
        assertEquals(2, sucursales.size());
        for (int i = 0; i < 2; i++) {
            assertEquals(nombre + " - sucursal " + (i + 1), sucursales.get(i).path("nombre").asText());
            assertEquals(giro, sucursales.get(i).path("tipoEstablecimiento").asText());
        }

        String rollback = nombre + " rollback";
        String duplicadas = """
                {"nombre":"%s","tipoEstablecimientoId":"%s","sucursales":[
                  {"nombre":"Centro","pais":"México","estado":"Jalisco"},
                  {"nombre":"centro","pais":"México","estado":"Colima"}
                ]}
                """.formatted(rollback, tipo);
        assertEquals(200, admin.write(establecimientos + "/" + tipo + "/estado", "PATCH", "{\"activo\":true}").statusCode());
        assertEquals(409, admin.write("/api/empresas/alta", "POST", duplicadas).statusCode());
        assertFalse(admin.get("/api/empresas").body().contains(rollback));
    }

    @Test
    void estudiosFiltranPorSucursalYProtegenLasRespuestas() throws Exception {
        var admin = new Browser();
        assertEquals(200, admin.post("login", credentials("admin@example.test", "IntegrationOnly!")).statusCode());
        var empleado = registered(address());
        String empleadoId = json.readTree(empleado.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(200, admin.write("/api/admin/users/" + empleadoId, "PUT",
                "{\"roles\":[\"USER_DATOS_EMPLEADO\"],\"enabled\":true}").statusCode());
        String empresa = id(admin.write("/api/empresas", "POST", "{\"nombre\":\"Mercado " + UUID.randomUUID() + "\"}"), 201);
        String centro = crearSucursal(admin, empresa, "Centro");
        String norte = crearSucursal(admin, empresa, "Norte");
        String producto = id(admin.write("/api/catalogo", "POST", """
                {"nombre":"Café %s","tipo":"PRODUCTO","descripcion":"Café","precio":20,
                 "asignaciones":[{"empresaId":"%s","precio":20,"sucursales":[{"sucursalId":"%s","activa":true}]}]}
                """.formatted(UUID.randomUUID(), empresa, centro)), 201);
        var tipos = empleado.get("/api/estudios/tipos");
        assertEquals(200, tipos.statusCode(), tipos.body());
        String seleccion = null;
        String precio = null;
        for (var tipo : json.readTree(tipos.body()).path("data")) {
            if ("SELECCION_UNICA".equals(tipo.path("formato").asText())) seleccion = tipo.path("id").asText();
            if ("PRECIO".equals(tipo.path("formato").asText())) precio = tipo.path("id").asText();
        }
        assertNotNull(seleccion);
        assertNotNull(precio);
        String creacion = """
                {"titulo":"Estudio de café","descripcion":"Evaluar el interés por sucursal","totalPreguntas":2,
                 "sucursales":["%s","%s"],"productos":["%s"],"preguntas":[
                   {"tipoId":"%s","texto":"¿Regresarías?","opciones":["Sí","No"]},
                   {"tipoId":"%s","productoId":"%s","texto":"¿Cuánto pagarías?","opciones":[]}
                 ]}
                """.formatted(centro, norte, producto, seleccion, precio, producto);
        String root = "/api/estudios";
        var empresas = empleado.get(root + "/empresas?q=Mercado");
        assertEquals(200, empresas.statusCode(), empresas.body());
        var sedes = empleado.get(root + "/sucursales?empresa=" + empresa);
        assertEquals(200, sedes.statusCode(), sedes.body());
        assertEquals(2, json.readTree(sedes.body()).path("data").path("items").size());
        String path = root + "/" + id(empleado.write(root, "POST", creacion), 201);

        var cliente = registered(address());
        assertEquals(403, cliente.write(root, "POST", creacion).statusCode());
        assertEquals(200, cliente.get(root).statusCode());
        var cuestionario = cliente.get(path + "?sucursal=" + centro);
        assertEquals(200, cuestionario.statusCode(), cuestionario.body());
        var preguntas = json.readTree(cuestionario.body()).path("data").path("preguntas");
        assertEquals(2, preguntas.size());
        assertEquals(1, json.readTree(cliente.get(path + "?sucursal=" + norte).body()).path("data").path("preguntas").size());
        String respuestas = """
                {"sucursalId":"%s","respuestas":[
                   {"preguntaId":"%s","valores":["Sí"]},{"preguntaId":"%s","valores":["25.50"]}
                ]}
                """.formatted(centro, preguntas.get(0).path("id").asText(), preguntas.get(1).path("id").asText());
        assertEquals(400, cliente.write(path + "/respuestas", "POST", respuestas.replace("25.50", "gratis")).statusCode());
        assertEquals(201, cliente.write(path + "/respuestas", "POST", respuestas).statusCode());
        assertEquals(409, cliente.write(path + "/respuestas", "POST", respuestas).statusCode());
        assertEquals(403, cliente.get(path + "/resultados?sucursal=" + centro).statusCode());

        String correo = address();
        var empresaCuenta = registered(correo);
        String cuentaId = json.readTree(empresaCuenta.get("/api/users/me").body()).path("data").path("id").asText();
        assertEquals(200, admin.write("/api/admin/users/" + cuentaId, "PUT",
                "{\"roles\":[\"USER_EMPRESA\"],\"enabled\":true}").statusCode());
        assertEquals(200, admin.write("/api/admin/catalogo/vinculo", "PUT",
                "{\"correo\":\"" + correo + "\",\"empresaId\":\"" + empresa + "\",\"sucursalId\":\"" + centro + "\"}").statusCode());
        assertEquals(200, empresaCuenta.get(root).statusCode());
        assertEquals(404, empresaCuenta.get(path + "/resultados?sucursal=" + norte).statusCode());
        assertEquals(403, empresaCuenta.write(path + "/estado", "PATCH", "{\"activo\":false}").statusCode());
        var resultados = empresaCuenta.get(path + "/resultados?sucursal=" + centro);
        assertEquals(200, resultados.statusCode(), resultados.body());
        var resultado = json.readTree(resultados.body()).path("data");
        assertEquals(1, resultado.path("total").asInt());
        assertEquals(25.5, resultado.path("preguntas").get(1).path("promedio").asDouble());
        assertFalse(resultados.body().contains("cuentaId"));
        String sinEstudio = crearSucursal(admin, empresa, "Sur");
        assertEquals(200, admin.write("/api/admin/users/" + cuentaId, "PUT", """
                {"roles":["USER_EMPRESA"],"enabled":true,"empresas":[
                  {"empresaId":"%s","sucursalId":"%s"},{"empresaId":"%s","sucursalId":"%s"}]}
                """.formatted(empresa, centro, empresa, sinEstudio)).statusCode());
        var alcance = json.readTree(empresaCuenta.get("/api/catalogo/alcance").body()).path("data").path("contextos");
        String contextoSur = null;
        for (var opcion : alcance) {
            if (sinEstudio.equals(opcion.path("sucursal").path("id").asText())) contextoSur = opcion.path("id").asText();
        }
        assertNotNull(contextoSur);
        var listaSur = empresaCuenta.get(root + "?contexto=" + contextoSur);
        assertEquals(200, listaSur.statusCode(), listaSur.body());
        assertTrue(json.readTree(listaSur.body()).path("data").path("items").isEmpty());
        assertEquals(404, empresaCuenta.get(path + "/resultados?sucursal=" + centro + "&contexto=" + contextoSur).statusCode());
        assertEquals(403, empresaCuenta.get(root + "?contexto=" + UUID.randomUUID()).statusCode());
        var catalogoSur = empresaCuenta.get("/api/catalogo?contexto=" + contextoSur);
        assertEquals(200, catalogoSur.statusCode(), catalogoSur.body());
        assertTrue(json.readTree(catalogoSur.body()).path("data").path("items").isEmpty());
        var generalSur = empresaCuenta.get("/api/catalogo?explorarCatalogo=true&contexto=" + contextoSur);
        assertEquals(200, generalSur.statusCode(), generalSur.body());
        assertTrue(generalSur.body().contains(producto));
        assertEquals(200, admin.write("/api/catalogo/" + producto + "/asignaciones/" + empresa + "/estado", "PATCH",
                "{\"activo\":false}").statusCode());
        var listado = admin.get("/api/catalogo?nombre=Caf%C3%A9");
        assertEquals(200, listado.statusCode(), listado.body());
        assertTrue(json.readTree(listado.body()).path("data").path("items").get(0).path("totalEmpresas").asInt() > 0);
        assertEquals(200, empleado.write(path + "/estado", "PATCH", "{\"activo\":false}").statusCode());
        assertEquals(404, cliente.get(path + "?sucursal=" + centro).statusCode());
    }

    private String crearSucursal(Browser admin, String empresa, String nombre) throws Exception {
        return id(admin.write("/api/empresas/" + empresa + "/sucursales", "POST",
                "{\"nombre\":\"" + nombre + "\",\"pais\":\"México\",\"estado\":\"Jalisco\"}"), 201);
    }

    private static String agregarCampo(String json, String campo) {
        return json.substring(0, json.length() - 1) + "," + campo + "}";
    }

    private String id(HttpResponse<String> response, int status) throws Exception {
        assertEquals(status, response.statusCode(), response.body());
        return json.readTree(response.body()).path("data").path("id").asText();
    }

    @Test
    void recoveryIsSingleUseAndRevokesExistingSessions() throws Exception {
        String email = address();
        var user = registered(email);
        var guest = new Browser();
        assertEquals(202, guest.post("recovery", "{\"email\":\"" + email + "\"}").statusCode());
        String message = mailbox.messages.poll(10, TimeUnit.SECONDS);
        assertNotNull(message);
        var token = Pattern.compile("restablecer=([A-Za-z0-9_-]{43})").matcher(message);
        assertTrue(token.find());
        String reset = "{\"token\":\"" + token.group(1) + "\",\"password\":\"" + NEW_PASSWORD + "\"}";
        assertEquals(200, guest.post("reset", reset).statusCode());
        assertEquals(400, guest.post("reset", reset).statusCode());
        assertEquals(401, user.get("/api/users/me").statusCode());
        assertEquals(401, guest.post("login", credentials(email, PASSWORD)).statusCode());
        assertEquals(200, guest.post("login", credentials(email, NEW_PASSWORD)).statusCode());
    }

    private Browser registered(String email) throws Exception {
        var browser = new Browser();
        assertEquals(200, browser.post("register", credentials(email, PASSWORD)).statusCode());
        assertEquals(200, browser.post("login", credentials(email, PASSWORD)).statusCode());
        return browser;
    }

    private String address() {
        return UUID.randomUUID() + "@example.test";
    }

    private String credentials(String email, String password) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
    }

    private class Browser {
        final CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        final HttpClient client = HttpClient.newBuilder().cookieHandler(cookies).build();

        HttpResponse<String> get(String path) throws Exception {
            return client.send(builder(path).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> post(String action, String body) throws Exception {
            return request("/api/auth/" + action, body, true);
        }

        HttpResponse<String> request(String path, String body, boolean csrf) throws Exception {
            return request(path, "POST", body, csrf);
        }

        HttpResponse<String> write(String path, String method, String body) throws Exception {
            return request(path, method, body, true);
        }

        HttpResponse<String> request(String path, String method, String body, boolean csrf) throws Exception {
            var request = builder(path).method(method, body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
            if (body != null) request.header("Content-Type", "application/json");
            if (csrf) {
                var controls = get("/api/auth/csrf");
                assertEquals(200, controls.statusCode());
                var token = Pattern.compile("\"token\"\\s*:\\s*\"([^\"]+)\"").matcher(controls.body());
                assertTrue(token.find());
                request.header("X-XSRF-TOKEN", token.group(1));
            }
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }

        private HttpRequest.Builder builder(String path) {
            return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).timeout(Duration.ofSeconds(15));
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MailConfiguration {
        @Bean Mailbox mailbox() { return new Mailbox(); }
    }

    static class Mailbox extends JavaMailSenderImpl {
        final LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();
        @Override public void send(SimpleMailMessage... input) {
            for (var message : input) messages.add(message.getText());
        }
    }
}
