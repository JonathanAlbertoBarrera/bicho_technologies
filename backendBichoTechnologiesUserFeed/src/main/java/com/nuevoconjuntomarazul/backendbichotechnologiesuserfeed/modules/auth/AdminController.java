package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo.AccesosEmpresa.Vinculo;
import jakarta.validation.Valid;
import java.util.List;
import jakarta.validation.constraints.*;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
class AdminController {
    private final IdentityAdmin admin;
    private final EntregaCredencial entrega;
    AdminController(IdentityAdmin admin, EntregaCredencial entrega) { this.admin = admin; this.entrega = entrega; }

    @GetMapping("/users") ApiResponse users(@RequestParam(defaultValue = "0") int page) {
        return ok("Usuarios", admin.users(page));
    }
    @GetMapping("/users/search") ApiResponse searchUsers(@RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "") String email) {
        return ok("Usuarios", admin.searchUsers(page, email));
    }
    @PostMapping("/users") ResponseEntity<ApiResponse> createUser(@Valid @RequestBody NewUser input) {
        var alta = admin.createUser(input.email(), input.roles(), input.empresas());
        boolean enviado = entrega.enviar(alta.perfil().email(), alta.password());
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(CacheControl.noStore())
                .body(created("Usuario creado", new UsuarioCreado(alta.perfil(), enviado ? null : alta.password(), enviado)));
    }
    @GetMapping("/users/{id}/empresas") ApiResponse accesos(@PathVariable UUID id) {
        return ok("Accesos empresariales", admin.accesos(id));
    }
    @PutMapping("/users/{id}") ApiResponse updateUser(@PathVariable UUID id, @Valid @RequestBody UpdateUser input) {
        return ok("Usuario actualizado", admin.updateUser(id, input.roles(), input.enabled(), input.empresas()));
    }
    @GetMapping("/roles") ApiResponse roles() { return ok("Roles", admin.listRoles()); }
    @PostMapping("/roles") @ResponseStatus(HttpStatus.CREATED) ApiResponse createRole(@Valid @RequestBody Name input) {
        return created("Rol creado", admin.createRole(input.name()));
    }
    @PutMapping("/roles/{name}") ApiResponse updateRole(@PathVariable String name, @Valid @RequestBody Grants input) {
        return ok("Permisos actualizados", admin.updateRole(name, input.permissions()));
    }
    @GetMapping("/permissions") ApiResponse permissions() { return ok("Permisos", admin.listPermissions()); }
    @PostMapping("/permissions") @ResponseStatus(HttpStatus.CREATED) ApiResponse createPermission(@Valid @RequestBody Name input) {
        return created("Permiso creado", admin.createPermission(input.name()));
    }
    private ApiResponse ok(String message, Object data) { return ApiResponse.success(HttpStatus.OK, message, data); }
    private ApiResponse created(String message, Object data) { return ApiResponse.success(HttpStatus.CREATED, message, data); }
    record Name(@NotBlank @Pattern(regexp = "[A-Z][A-Z0-9_]{2,59}") String name) {}
    record Grants(@NotNull @Size(max = 100) Set<@NotBlank @Size(max = 80) String> permissions) {}
    record NewUser(@NotBlank @Email @Size(max = 254) String email,
                   @NotEmpty @Size(max = 30) Set<@NotBlank @Size(max = 60) String> roles,
                   @Size(max = 500) List<@NotNull @Valid Vinculo> empresas) {}
    record UpdateUser(@NotEmpty @Size(max = 30) Set<@NotBlank @Size(max = 60) String> roles, @NotNull Boolean enabled,
                      @Size(max = 500) List<@NotNull @Valid Vinculo> empresas) {}
    record UsuarioCreado(Accounts.Profile perfil, String password, boolean correoEnviado) {}
}
