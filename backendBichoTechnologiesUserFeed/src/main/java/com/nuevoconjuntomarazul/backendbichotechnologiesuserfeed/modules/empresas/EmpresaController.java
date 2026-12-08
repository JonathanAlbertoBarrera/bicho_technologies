package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.empresas;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo.Sucursales;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogossistema.CatalogosSistema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/empresas")
class EmpresaController {
    private final Empresas empresas;

    EmpresaController(Empresas empresas) { this.empresas = empresas; }

    @GetMapping
    ApiResponse list(@RequestParam(defaultValue = "0") @Min(0) int page,
                     @RequestParam(required = false) Boolean activa,
                     @RequestParam(defaultValue = "") @Size(max = 160) String nombre) {
        return ApiResponse.success(HttpStatus.OK, "Empresas", empresas.list(page, activa, nombre));
    }

    @GetMapping("/tipos-establecimiento")
    ApiResponse tiposEstablecimiento() {
        return ApiResponse.success(HttpStatus.OK, "Tipos de establecimiento", empresas.tiposEstablecimiento());
    }

    @GetMapping("/{id}")
    ApiResponse detail(@PathVariable UUID id) {
        return ApiResponse.success(HttpStatus.OK, "Empresa", empresas.detail(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse create(@Valid @RequestBody Nombre input) {
        return ApiResponse.success(HttpStatus.CREATED, "Empresa creada", empresas.create(input.nombre(), input.tipoEstablecimientoId()));
    }

    @PostMapping("/alta")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse alta(@Valid @RequestBody AltaEmpresa input) {
        return ApiResponse.success(HttpStatus.CREATED, "Empresa y sucursales registradas", empresas.alta(input));
    }

    @PutMapping("/{id}")
    ApiResponse update(@PathVariable UUID id, @Valid @RequestBody Nombre input) {
        return ApiResponse.success(HttpStatus.OK, "Empresa actualizada", empresas.update(id, input.nombre(), input.tipoEstablecimientoId()));
    }

    @PatchMapping("/{id}/estatus")
    ApiResponse status(@PathVariable UUID id, @Valid @RequestBody Estatus input) {
        return ApiResponse.success(HttpStatus.OK, "Estatus actualizado", empresas.status(id, input.activa()));
    }

    record AltaEmpresa(@NotBlank @Size(max = 160) String nombre,
                       UUID tipoEstablecimientoId, @Size(min = 1, max = 100) List<@NotNull @Valid PrimeraSucursal> sucursales,
                       @Valid PrimeraSucursal sucursal) {}
    record PrimeraSucursal(@Size(max = 160) String nombre, @NotBlank @Size(max = 80) String pais,
                           @NotBlank @Size(max = 100) String estado, @Size(max = 250) String direccion) {}
    record Nombre(@NotBlank @Size(max = 160) String nombre, UUID tipoEstablecimientoId) {}
    record Estatus(@NotNull Boolean activa) {}
}

@Service
@Transactional(readOnly = true)
class Empresas {
    private final EmpresaRepository repository;

    private final Sucursales sucursales;
    private final CatalogosSistema catalogos;

    Empresas(EmpresaRepository repository, Sucursales sucursales, CatalogosSistema catalogos) {
        this.repository = repository;
        this.sucursales = sucursales;
        this.catalogos = catalogos;
    }

    List<CatalogosSistema.Vista> tiposEstablecimiento() { return catalogos.establecimientosActivos(); }

    public EmpresaPage list(int page, Boolean activa, String nombre) {
        var pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var term = nombre.strip();
        var result = term.isEmpty()
                ? (activa == null ? repository.findAll(pageable) : repository.findByActiva(activa, pageable))
                : (activa == null ? repository.findByNombreContainingIgnoreCase(term, pageable)
                        : repository.findByActivaAndNombreContainingIgnoreCase(activa, term, pageable));
        return new EmpresaPage(result.stream().map(empresa -> new EmpresaSummary(
                empresa.id, empresa.nombre, empresa.activa, empresa.tipoEstablecimientoId)).toList(), result.getNumber(), result.hasNext(), result.getTotalPages());
    }

    public EmpresaView detail(UUID id) { return view(find(id)); }

    @Transactional
    public EmpresaView create(String nombre, UUID tipoEstablecimientoId) {
        var empresa = new Empresa(nombre);
        asignarTipo(empresa, tipoEstablecimientoId);
        return view(repository.save(empresa));
    }

    @Transactional
    public EmpresaView alta(EmpresaController.AltaEmpresa input) {
        var ramas = input.sucursales();
        if (ramas == null && input.sucursal() != null) ramas = List.of(input.sucursal());
        if (ramas == null || (input.sucursales() != null && input.tipoEstablecimientoId() == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indica el tipo de establecimiento y al menos una sucursal.");
        }
        var empresa = new Empresa(input.nombre());
        asignarTipo(empresa, input.tipoEstablecimientoId());
        repository.save(empresa);
        for (var rama : ramas) {
            String nombre = rama.nombre() == null || rama.nombre().isBlank() ? empresa.nombre : rama.nombre();
            sucursales.crearEnAlta(empresa.id, nombre, rama.pais(), rama.estado(), rama.direccion());
        }
        return view(empresa);
    }

    @Transactional
    public EmpresaView update(UUID id, String nombre, UUID tipoEstablecimientoId) {
        var empresa = find(id);
        asignarTipo(empresa, tipoEstablecimientoId);
        empresa.nombre = nombre.strip();
        empresa.updatedAt = OffsetDateTime.now();
        return view(empresa);
    }

    @Transactional
    public EmpresaView status(UUID id, boolean activa) {
        var empresa = find(id);
        if (empresa.activa != activa) {
            empresa.activa = activa;
            empresa.updatedAt = OffsetDateTime.now();
        }
        return view(empresa);
    }

    private void asignarTipo(Empresa empresa, UUID tipo) {
        if (tipo != null && !tipo.equals(empresa.tipoEstablecimientoId)) {
            catalogos.validarEstablecimiento(tipo);
            empresa.tipoEstablecimientoId = tipo;
        }
    }

    private Empresa find(UUID id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa no encontrada."));
    }

    private EmpresaView view(Empresa empresa) {
        return new EmpresaView(empresa.id, empresa.nombre, empresa.activa, empresa.createdAt, empresa.updatedAt, empresa.tipoEstablecimientoId);
    }

    record EmpresaView(UUID id, String nombre, boolean activa, OffsetDateTime createdAt, OffsetDateTime updatedAt, UUID tipoEstablecimientoId) {}
    record EmpresaSummary(UUID id, String nombre, boolean activa, UUID tipoEstablecimientoId) {}
    record EmpresaPage(List<EmpresaSummary> items, int page, boolean hasNext, int totalPages) {}
}
