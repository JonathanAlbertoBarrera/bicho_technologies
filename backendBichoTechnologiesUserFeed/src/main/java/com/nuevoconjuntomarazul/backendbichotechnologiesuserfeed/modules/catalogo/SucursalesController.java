package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/empresas/{empresaId}/sucursales")
class SucursalesController {
    private final Sucursales service;
    SucursalesController(Sucursales service) { this.service = service; }

    @GetMapping ApiResponse listar(@PathVariable UUID empresaId) {
        return ApiResponse.success(HttpStatus.OK, "Sucursales", service.listar(empresaId));
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    ApiResponse crear(@PathVariable UUID empresaId, @Valid @RequestBody DatosSucursal input) {
        return ApiResponse.success(HttpStatus.CREATED, "Sucursal registrada", service.guardar(empresaId, null, input));
    }
    @PutMapping("/{sucursalId}")
    ApiResponse modificar(@PathVariable UUID empresaId, @PathVariable UUID sucursalId, @Valid @RequestBody DatosSucursal input) {
        return ApiResponse.success(HttpStatus.OK, "Sucursal actualizada", service.guardar(empresaId, sucursalId, input));
    }
    @PatchMapping("/{sucursalId}/estado")
    ApiResponse estado(@PathVariable UUID empresaId, @PathVariable UUID sucursalId, @Valid @RequestBody EstadoCatalogo input) {
        return ApiResponse.success(HttpStatus.OK, "Estado actualizado", service.estado(empresaId, sucursalId, input.activo()));
    }
}
