package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.empresas;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.common.ApiResponse;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo.Sucursales;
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

    @GetMapping("/{id}")
    ApiResponse detail(@PathVariable UUID id) {
        return ApiResponse.success(HttpStatus.OK, "Empresa", empresas.detail(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse create(@Valid @RequestBody Nombre input) {
        return ApiResponse.success(HttpStatus.CREATED, "Empresa creada", empresas.create(input.nombre()));
    }

    @PostMapping("/alta")
    @ResponseStatus(HttpStatus.CREATED)
    ApiResponse alta(@Valid @RequestBody AltaEmpresa input) {
        return ApiResponse.success(HttpStatus.CREATED, "Empresa y primera sucursal registradas", empresas.alta(input));
    }

    @PutMapping("/{id}")
    ApiResponse update(@PathVariable UUID id, @Valid @RequestBody Nombre input) {
        return ApiResponse.success(HttpStatus.OK, "Empresa actualizada", empresas.update(id, input.nombre()));
    }

    @PatchMapping("/{id}/estatus")
    ApiResponse status(@PathVariable UUID id, @Valid @RequestBody Estatus input) {
        return ApiResponse.success(HttpStatus.OK, "Estatus actualizado", empresas.status(id, input.activa()));
    }

    record AltaEmpresa(@NotBlank @Size(max = 160) String nombre, @NotNull @Valid PrimeraSucursal sucursal) {}
    record PrimeraSucursal(@Size(max = 160) String nombre, @NotBlank @Size(max = 80) String pais,
                           @NotBlank @Size(max = 100) String estado, @Size(max = 250) String direccion) {}
    record Nombre(@NotBlank @Size(max = 160) String nombre) {}
    record Estatus(@NotNull Boolean activa) {}
}

@Service
@Transactional(readOnly = true)
class Empresas {
    private final EmpresaRepository repository;

    private final Sucursales sucursales;
    Empresas(EmpresaRepository repository, Sucursales sucursales) { this.repository = repository; this.sucursales = sucursales; }

    public EmpresaPage list(int page, Boolean activa, String nombre) {
        var pageable = PageRequest.of(page, 10, Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var term = nombre.strip();
        var result = term.isEmpty()
                ? (activa == null ? repository.findAll(pageable) : repository.findByActiva(activa, pageable))
                : (activa == null ? repository.findByNombreContainingIgnoreCase(term, pageable)
                        : repository.findByActivaAndNombreContainingIgnoreCase(activa, term, pageable));
        return new EmpresaPage(result.stream().map(empresa -> new EmpresaSummary(
                empresa.id, empresa.nombre, empresa.activa)).toList(), result.getNumber(), result.hasNext(), result.getTotalPages());
    }

    public EmpresaView detail(UUID id) { return view(find(id)); }

    @Transactional
    public EmpresaView create(String nombre) { return view(repository.save(new Empresa(nombre))); }

    @Transactional
    public EmpresaView alta(EmpresaController.AltaEmpresa input) {
        var empresa = repository.save(new Empresa(input.nombre()));
        var sucursal = input.sucursal();
        String nombre = sucursal.nombre() == null || sucursal.nombre().isBlank() ? input.nombre() : sucursal.nombre();
        sucursales.crearPrimera(empresa.id, nombre, sucursal.pais(), sucursal.estado(), sucursal.direccion());
        return view(empresa);
    }

    @Transactional
    public EmpresaView update(UUID id, String nombre) {
        var empresa = find(id);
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

    private Empresa find(UUID id) {
        return repository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa no encontrada."));
    }

    private EmpresaView view(Empresa empresa) {
        return new EmpresaView(empresa.id, empresa.nombre, empresa.activa, empresa.createdAt, empresa.updatedAt);
    }

    record EmpresaView(UUID id, String nombre, boolean activa, OffsetDateTime createdAt, OffsetDateTime updatedAt) {}
    record EmpresaSummary(UUID id, String nombre, boolean activa) {}
    record EmpresaPage(List<EmpresaSummary> items, int page, boolean hasNext, int totalPages) {}
}
