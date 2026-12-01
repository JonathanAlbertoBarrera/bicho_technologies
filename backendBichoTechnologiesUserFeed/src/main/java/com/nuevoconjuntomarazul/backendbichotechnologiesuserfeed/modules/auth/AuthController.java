package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import java.util.UUID;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
class AuthController {
    private final Accounts accounts;
    private final Sessions sessions;
    private final AuthLimits limits;
    private final AuthSettings settings;
    private final PasswordRecovery recovery;
    private final AccessPolicy access;

    AuthController(Accounts accounts, Sessions sessions, AuthLimits limits, AuthSettings settings,
                   PasswordRecovery recovery, AccessPolicy access) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.limits = limits;
        this.settings = settings;
        this.recovery = recovery;
        this.access = access;
    }

    @GetMapping("/auth/csrf")
    ApiResponse csrf(CsrfToken csrf) {
        return ok("Configuración de acceso", new Csrf(csrf.getHeaderName(), csrf.getToken(), settings.googleEnabled(), recovery.enabled()));
    }

    @PostMapping("/auth/register")
    
    ApiResponse register(@Valid @RequestBody Registration input, HttpServletRequest request) {
        String email = Accounts.normalize(input.email());
        limits.check("register", request.getRemoteAddr(), email, 15, 4);
        accounts.register(email, input.password());
        return ok("Solicitud de registro procesada", null);
    }

    @PostMapping("/auth/login")
    
    ApiResponse login(@Valid @RequestBody Login input, HttpServletRequest request, HttpServletResponse response) {
        String email = Accounts.normalize(input.email());
        limits.check("login", request.getRemoteAddr(), email, 40, 12);
        if (!accounts.login(email, input.password(), response)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "El correo o la contraseña no coinciden.");
        }
        return ok("Sesión iniciada", null);
    }

    @PostMapping("/auth/refresh")
    
    ApiResponse refresh(HttpServletRequest request, HttpServletResponse response) {
        limits.check("refresh", request.getRemoteAddr(), null, 150, 0);
        if (!sessions.refresh(request, response)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return ok("Sesión renovada", null);
    }

    @PostMapping("/auth/logout")
    
    ApiResponse logout(HttpServletRequest request, HttpServletResponse response) {
        sessions.logout(request, response);
        return ok("Sesión cerrada", null);
    }

    @PostMapping("/auth/recovery")
    @ResponseStatus(HttpStatus.ACCEPTED)
    ApiResponse recover(@Valid @RequestBody Recovery input, HttpServletRequest request) {
        String email = Accounts.normalize(input.email());
        limits.check("recovery", request.getRemoteAddr(), email, 10, 3);
        recovery.request(email);
        return ApiResponse.success(HttpStatus.ACCEPTED, "Solicitud recibida", null);
    }

    @PostMapping("/auth/reset")
    
    ApiResponse reset(@Valid @RequestBody Reset input, HttpServletRequest request, HttpServletResponse response) {
        limits.check("reset", request.getRemoteAddr(), null, 12, 0);
        if (!accounts.reset(input.token(), input.password())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El enlace es inválido o venció.");
        sessions.logout(request, response);
        return ok("Contraseña actualizada", null);
    }

    @GetMapping("/users/me")
    ApiResponse me(JwtAuthenticationToken principal) {
        return ok("Perfil", readAccount(UUID.fromString(principal.getToken().getSubject())));
    }

    @GetMapping("/users/{id}")
    ApiResponse user(@PathVariable UUID id, JwtAuthenticationToken principal) {
        if (!access.canReadAccount(principal, id)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return ok("Perfil", readAccount(id));
    }

    private Accounts.Profile readAccount(UUID id) {
        return accounts.profile(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private ApiResponse ok(String message, Object data) { return ApiResponse.success(HttpStatus.OK, message, data); }

    record Csrf(String header, String token, boolean googleEnabled, boolean recoveryEnabled) {}
    record Registration(@NotBlank @Email @Size(max = 254) String email,
                        @NotBlank @Size(min = 8, max = 128) String password) {}
    record Login(@NotBlank @Email @Size(max = 254) String email,
                 @NotBlank @Size(max = 128) String password) {}
    record Recovery(@NotBlank @Email @Size(max = 254) String email) {}
    record Reset(@NotBlank @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
                 @NotBlank @Size(min = 8, max = 128) String password) {}
}
