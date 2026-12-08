package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogossistema;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/catalogos-sistema/{grupo}")
class CatalogosSistemaController {
    private final CatalogosSistema catalogos;

    CatalogosSistemaController(CatalogosSistema catalogos) { this.catalogos = catalogos; }

    @GetMapping
    ApiResponse listar(@PathVariable String grupo, @RequestParam(defaultValue = "0") @Min(0) int page,
                       @RequestParam(required = false) Boolean activo,
                       @RequestParam(defaultValue = "") @Size(max = 100) String nombre) {
        return ApiResponse.success(HttpStatus.OK, "Catálogo", catalogos.listar(grupo, page, activo, nombre));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse crear(@PathVariable String grupo, @Valid @RequestBody CatalogosSistema.Datos datos) {
        return ApiResponse.success(HttpStatus.CREATED, "Registro creado", catalogos.guardar(grupo, null, datos));
    }

    @PutMapping("/{id}")
    ApiResponse editar(@PathVariable String grupo, @PathVariable UUID id, @Valid @RequestBody CatalogosSistema.Datos datos) {
        return ApiResponse.success(HttpStatus.OK, "Registro actualizado", catalogos.guardar(grupo, id, datos));
    }

    @PatchMapping("/{id}/estado")
    ApiResponse estado(@PathVariable String grupo, @PathVariable UUID id, @Valid @RequestBody Estado datos) {
        return ApiResponse.success(HttpStatus.OK, "Estado actualizado", catalogos.estado(grupo, id, datos.activo()));
    }

    record Estado(@NotNull Boolean activo) {}
}
