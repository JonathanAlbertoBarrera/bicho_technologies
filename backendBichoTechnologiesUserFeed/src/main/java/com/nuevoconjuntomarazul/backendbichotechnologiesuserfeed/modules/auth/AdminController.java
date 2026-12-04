package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.auth;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
class AdminController {
    private final IdentityAdmin admin;
    AdminController(IdentityAdmin admin) { this.admin = admin; }

    @GetMapping("/users") ApiResponse users(@RequestParam(defaultValue = "0") int page) {
        return ok("Usuarios", admin.users(page));
    }
    @GetMapping("/users/search") ApiResponse searchUsers(@RequestParam(defaultValue = "0") int page,
                                                        @RequestParam(defaultValue = "") String email) {
        return ok("Usuarios", admin.searchUsers(page, email));
    }
    @PostMapping("/users") @ResponseStatus(HttpStatus.CREATED) ApiResponse createUser(@Valid @RequestBody NewUser input) {
        return created("Usuario creado", admin.createUser(input.email(), input.password(), input.roles()));
    }
    @PutMapping("/users/{id}") ApiResponse updateUser(@PathVariable UUID id, @Valid @RequestBody UpdateUser input) {
        return ok("Usuario actualizado", admin.updateUser(id, input.roles(), input.enabled()));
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
    record NewUser(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 128) String password,
                   @NotEmpty @Size(max = 30) Set<@NotBlank @Size(max = 60) String> roles) {}
    record UpdateUser(@NotEmpty @Size(max = 30) Set<@NotBlank @Size(max = 60) String> roles, @NotNull Boolean enabled) {}
}
