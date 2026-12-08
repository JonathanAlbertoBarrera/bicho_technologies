package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogossistema;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

interface EntradasCatalogo extends JpaRepository<EntradaCatalogo, UUID>, JpaSpecificationExecutor<EntradaCatalogo> {
    List<EntradaCatalogo> findByGrupoAndActivoTrueOrderByNombreAsc(String grupo);
}

@Service
@Transactional(readOnly = true)
public class CatalogosSistema {
    public static final String ESTABLECIMIENTOS = "tipo_establecimiento";
    private static final String PREGUNTAS = "tipo_pregunta";
    private final EntradasCatalogo repository;

    CatalogosSistema(EntradasCatalogo repository) { this.repository = repository; }

    Pagina listar(String grupo, int pagina, Boolean activo, String nombre) {
        validarGrupo(grupo);
        Page<EntradaCatalogo> result = repository.findAll((root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(cb.equal(root.get("grupo"), grupo));
            if (activo != null) predicates.add(cb.equal(root.get("activo"), activo));
            var term = nombre.strip().toLowerCase(java.util.Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%").replace("_", "!_");
            if (!term.isEmpty()) predicates.add(cb.like(cb.lower(root.get("nombre")), "%" + term + "%", '!'));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        }, PageRequest.of(pagina, 10, Sort.by("nombre", "id")));
        return new Pagina(result.stream().map(CatalogosSistema::vista).toList(), result.getNumber(), result.getTotalPages());
    }

    public List<Vista> establecimientosActivos() {
        return repository.findByGrupoAndActivoTrueOrderByNombreAsc(ESTABLECIMIENTOS)
                .stream().map(CatalogosSistema::vista).toList();
    }

    public void validarEstablecimiento(UUID id) {
        var tipo = repository.findById(id).filter(t -> t.grupo.equals(ESTABLECIMIENTOS) && t.activo);
        if (tipo.isEmpty()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un tipo de establecimiento activo.");
    }

    @Transactional
    Vista guardar(String grupo, UUID id, Datos datos) {
        validarGrupo(grupo);
        if (PREGUNTAS.equals(grupo) != (datos.formato() != null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El formato de respuesta solo se indica en tipos de pregunta y es obligatorio.");
        }
        var entrada = id == null ? new EntradaCatalogo(grupo) : encontrar(grupo, id);
        entrada.nombre = datos.nombre().strip();
        entrada.formato = datos.formato();
        return vista(repository.save(entrada));
    }

    @Transactional
    Vista estado(String grupo, UUID id, boolean activo) {
        var entrada = encontrar(grupo, id);
        entrada.activo = activo;
        return vista(entrada);
    }

    private EntradaCatalogo encontrar(String grupo, UUID id) {
        validarGrupo(grupo);
        return repository.findById(id).filter(entrada -> entrada.grupo.equals(grupo))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro de catálogo no encontrado."));
    }

    private static void validarGrupo(String grupo) {
        if (!ESTABLECIMIENTOS.equals(grupo) && !PREGUNTAS.equals(grupo)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Catálogo no encontrado.");
        }
    }

    private static Vista vista(EntradaCatalogo e) { return new Vista(e.id, e.nombre, e.formato, e.activo); }

    record Datos(@NotBlank @Size(max = 100) String nombre, EntradaCatalogo.Formato formato) {}
    public record Vista(UUID id, String nombre, EntradaCatalogo.Formato formato, boolean activo) {}
    record Pagina(List<Vista> items, int page, int totalPages) {}
}
