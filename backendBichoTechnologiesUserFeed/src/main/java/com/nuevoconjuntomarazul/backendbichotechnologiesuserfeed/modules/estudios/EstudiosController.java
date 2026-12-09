package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.estudios;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/estudios")
class EstudiosController {
    private final Estudios estudios;

    EstudiosController(Estudios estudios) { this.estudios = estudios; }

    @GetMapping
    ApiResponse listar(Authentication auth, @RequestParam(required = false) UUID contexto, @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ApiResponse.success(HttpStatus.OK, "Estudios", estudios.listar(auth, page, contexto));
    }

    @GetMapping("/sucursales")
    ApiResponse sedes(@RequestParam(defaultValue = "") @Size(max = 160) String q,
                     @RequestParam(required = false) UUID empresa,
                     @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ApiResponse.success(HttpStatus.OK, "Sucursales disponibles", estudios.sedes(q, empresa, page));
    }

    @GetMapping("/empresas")
    ApiResponse empresas(@RequestParam(defaultValue = "") @Size(max = 160) String q,
                         @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ApiResponse.success(HttpStatus.OK, "Empresas disponibles", estudios.empresas(q, page));
    }

    @PostMapping("/productos")
    ApiResponse productos(@Valid @RequestBody Cobertura input) {
        return ApiResponse.success(HttpStatus.OK, "Productos disponibles", estudios.productos(input.sucursales()));
    }

    @GetMapping("/tipos")
    ApiResponse tipos() {
        return ApiResponse.success(HttpStatus.OK, "Tipos de pregunta", estudios.tipos());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse crear(Authentication auth, @Valid @RequestBody Crear input) {
        return ApiResponse.success(HttpStatus.CREATED, "Estudio publicado", estudios.crear(auth, input));
    }

    @GetMapping("/{id}")
    ApiResponse detalle(Authentication auth, @PathVariable UUID id, @RequestParam(required = false) UUID sucursal,
                        @RequestParam(required = false) UUID contexto) {
        return ApiResponse.success(HttpStatus.OK, "Estudio", estudios.detalle(auth, id, sucursal, contexto));
    }

    @PatchMapping("/{id}/estado")
    ApiResponse estado(@PathVariable UUID id, @Valid @RequestBody Estado input) {
        estudios.estado(id, input.activo());
        return ApiResponse.success(HttpStatus.OK, "Estado actualizado", null);
    }

    @PostMapping("/{id}/respuestas")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse responder(Authentication auth, @PathVariable UUID id, @Valid @RequestBody Respuesta input,
                        @RequestParam(required = false) UUID contexto) {
        estudios.responder(auth, id, input, contexto);
        return ApiResponse.success(HttpStatus.CREATED, "Respuesta registrada", null);
    }

    @GetMapping("/{id}/resultados")
    ApiResponse resultados(Authentication auth, @PathVariable UUID id, @RequestParam UUID sucursal, @RequestParam(required = false) UUID contexto,
                           @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ApiResponse.success(HttpStatus.OK, "Resultados", estudios.resultados(auth, id, sucursal, page, contexto));
    }

    record Cobertura(@NotEmpty @Size(max = 100) List<@NotNull UUID> sucursales) {}
    record Crear(@NotBlank @Size(max = 160) String titulo, @NotBlank @Size(max = 2000) String descripcion,
                 @Min(1) @Max(50) int totalPreguntas,
                 @NotEmpty @Size(max = 100) List<@NotNull UUID> sucursales,
                 @NotEmpty @Size(max = 100) List<@NotNull UUID> productos,
                 @NotEmpty @Size(max = 50) List<@NotNull @Valid Pregunta> preguntas) {}
    record Pregunta(UUID productoId, @NotNull UUID tipoId, @NotBlank @Size(max = 500) String texto,
                    @NotNull @Size(max = 20) List<@NotBlank @Size(max = 160) String> opciones) {}
    record Respuesta(@NotNull UUID sucursalId, @NotEmpty @Size(max = 50) List<@NotNull @Valid Valor> respuestas) {}
    record Valor(@NotNull UUID preguntaId, @NotEmpty @Size(max = 20) List<@NotBlank @Size(max = 2000) String> valores) {}
    record Estado(@NotNull Boolean activo) {}
}
