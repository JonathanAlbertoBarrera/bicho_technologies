package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
class CatalogoController {
    private final Catalogo catalogo;
    CatalogoController(Catalogo catalogo) { this.catalogo = catalogo; }

    @GetMapping("/api/catalogo/alcance")
    ApiResponse alcance(Authentication auth) { return ok(catalogo.alcance(auth)); }

    @GetMapping("/api/catalogo/empresas")
    ApiResponse empresas(Authentication auth, @RequestParam(defaultValue = "") @Size(max = 160) String nombre,
            @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ok(catalogo.empresas(auth, nombre, page));
    }

    @GetMapping("/api/catalogo/empresas/pagina")
    ApiResponse paginaEmpresas(Authentication auth, @RequestParam(defaultValue = "") @Size(max = 160) String nombre,
            @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ok(catalogo.paginaEmpresas(auth, nombre, page));
    }

    @PutMapping("/api/admin/catalogo/vinculo")
    ApiResponse vincular(@Valid @RequestBody VinculoCuenta input) { return ok(catalogo.vincular(input)); }

    @GetMapping("/api/catalogo")
    ApiResponse listar(Authentication auth, @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "") @Size(max = 160) String nombre,
            @RequestParam(required = false) TipoArticulo tipo,
            @RequestParam(defaultValue = "") @Size(max = 48) String etiqueta,
            @RequestParam(required = false) UUID empresaEtiqueta, @RequestParam(required = false) UUID sucursalEtiqueta,
            @RequestParam(defaultValue = "false") boolean explorarCatalogo) {
        return ok(catalogo.listar(auth, page, nombre, tipo, etiqueta, empresaEtiqueta, sucursalEtiqueta, explorarCatalogo));
    }

    @GetMapping("/api/catalogo/etiquetas")
    ApiResponse etiquetas(Authentication auth, @RequestParam(required = false) UUID empresaId,
            @RequestParam(defaultValue = "") @Size(max = 48) String nombre, @RequestParam(required = false) UUID sucursalId) {
        return ok(catalogo.etiquetasCatalogo(auth, empresaId, sucursalId, nombre));
    }

    @PostMapping("/api/catalogo")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse crear(Authentication auth, @Valid @RequestBody DatosArticulo input) {
        return ApiResponse.success(HttpStatus.CREATED, "Registro creado.", catalogo.crear(auth, input));
    }

    @PutMapping("/api/catalogo/{id}")
    ApiResponse modificar(Authentication auth, @PathVariable UUID id, @Valid @RequestBody DatosArticulo input) {
        return ok(catalogo.modificar(auth, id, input));
    }

    @PatchMapping("/api/catalogo/{id}/estado")
    ApiResponse estado(Authentication auth, @PathVariable UUID id, @Valid @RequestBody EstadoCatalogo input) {
        return ok(catalogo.estado(auth, id, input.activo()));
    }

    @GetMapping("/api/catalogo/{id}/asignaciones")
    ApiResponse asignaciones(Authentication auth, @PathVariable UUID id) { return ok(catalogo.asignaciones(auth, id)); }

    @PutMapping("/api/catalogo/{id}/asignaciones/lote")
    ApiResponse asignarLote(Authentication auth, @PathVariable UUID id, @Valid @RequestBody LoteAsignaciones input) {
        return ok(catalogo.asignarLote(auth, id, input));
    }

    @PutMapping("/api/catalogo/{id}/asignaciones")
    ApiResponse asignar(Authentication auth, @PathVariable UUID id, @Valid @RequestBody DatosAsignacion input) {
        return ok(catalogo.asignar(auth, id, input));
    }

    @PatchMapping("/api/catalogo/{id}/asignaciones/{empresaId}/estado")
    ApiResponse estadoAsignacion(Authentication auth, @PathVariable UUID id, @PathVariable UUID empresaId,
            @Valid @RequestBody EstadoCatalogo input) {
        return ok(catalogo.estadoAsignacion(auth, id, empresaId, input.activo()));
    }

    @GetMapping("/api/catalogo/empresas/{empresaId}/sucursales")
    ApiResponse sucursales(Authentication auth, @PathVariable UUID empresaId) { return ok(catalogo.sucursales(auth, empresaId)); }

    @PutMapping("/api/catalogo/{id}/asignaciones/{empresaId}/sucursal")
    ApiResponse guardarSucursal(Authentication auth, @PathVariable UUID id, @PathVariable UUID empresaId,
            @Valid @RequestBody DatosCobertura input) {
        return ok(catalogo.guardarSucursal(auth, id, empresaId, input));
    }

    @GetMapping("/api/catalogo/{id}/precios")
    ApiResponse precios(Authentication auth, @PathVariable UUID id, @RequestParam(required = false) UUID empresaId,
            @RequestParam(required = false) UUID sucursalId, @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ok(catalogo.precios(auth, id, empresaId, sucursalId, page));
    }

    @GetMapping("/api/catalogo/{id}/imagen")
    ResponseEntity<byte[]> imagen(Authentication auth, @PathVariable UUID id) {
        var archivo = catalogo.imagen(auth, id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(archivo.mime()))
                .cacheControl(CacheControl.noStore()).header("X-Content-Type-Options", "nosniff").body(archivo.bytes());
    }

    private ApiResponse ok(Object value) { return ApiResponse.success(HttpStatus.OK, "Solicitud completada.", value); }
}
