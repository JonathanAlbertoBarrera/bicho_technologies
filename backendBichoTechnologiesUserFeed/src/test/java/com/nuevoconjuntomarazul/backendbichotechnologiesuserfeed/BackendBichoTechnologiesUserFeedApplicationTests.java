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
        assertEquals(201, admin.write("/api/admin/users", "POST",
                "{\"email\":\"" + address() + "\",\"password\":\"TempTest!\",\"roles\":[\"USER_EMPRESA\",\"USER_ENCUESTADO\"]}").statusCode());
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
