package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.estudios;

import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo.AccesosEmpresa;
import com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo.AccesosEmpresa.Vinculo;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class Estudios {
    static final String GESTIONAR = "PERM_ESTUDIO_GESTIONAR";
    static final String EMPRESA = "PERM_ESTUDIO_RESULTADOS_EMPRESA";
    static final String RESPONDER = "PERM_ESTUDIO_RESPONDER";
    private static final int PAGINA = 10;
    private static final String SEDE = """
            from Sucursal s join Empresa e on e.id = s.empresaId
            where s.activa = true and e.activa = true
            """;
    private static final String VINCULO = """
            exists (select 1 from EmpresaCuenta c where c.cuentaId = :cuenta and c.empresaId = s.empresaId
                and (c.sucursalId is null or c.sucursalId = s.id))
            """;
    private final EntityManager em;

    private final AccesosEmpresa accesos;

    Estudios(EntityManager em, AccesosEmpresa accesos) { this.em = em; this.accesos = accesos; }

    Pagina<Ficha> listar(Authentication auth, int page, UUID contextoId) {
        var contexto = contexto(auth, contextoId);
        String where = filtro(auth, contexto);
        var consulta = em.createQuery("select e from Estudio e" + where + " order by e.creado desc, e.id", Estudio.class);
        var total = em.createQuery("select count(e) from Estudio e" + where, Long.class);
        if (!tiene(auth, GESTIONAR) && tiene(auth, EMPRESA)) {
            consulta.setParameter("cuenta", cuenta(auth));
            total.setParameter("cuenta", cuenta(auth));
            bindContexto(consulta, contexto);
            bindContexto(total, contexto);
        }
        var filas = consulta.setFirstResult(offset(page)).setMaxResults(PAGINA).getResultList().stream()
                .map(e -> ficha(e, visibles(auth, e, contexto))).toList();
        return pagina(filas, page, total.getSingleResult());
    }

    private String filtro(Authentication auth, Vinculo contexto) {
        if (tiene(auth, GESTIONAR)) return "";
        if (tiene(auth, EMPRESA)) {
            return " where exists (select 1 from Sucursal s where s.id member of e.sucursales and " + VINCULO + filtroContexto(contexto) + ")";
        }
        return """
                where e.activo = true and exists (
                    select 1 from Sucursal s join Empresa org on org.id = s.empresaId
                    where s.activa = true and org.activa = true and s.id member of e.sucursales
                )
                """.indent(1);
    }

    Pagina<EmpresaOpcion> empresas(String q, int page) {
        String where = """
                from Empresa e where e.activa = true and lower(e.nombre) like :q escape '!'
                  and exists (select 1 from Sucursal s where s.empresaId = e.id and s.activa = true)
                """;
        var term = termino(q);
        var rows = em.createQuery("select e.id, e.nombre " + where + " order by e.nombre, e.id", Object[].class)
                .setParameter("q", term).setFirstResult(offset(page)).setMaxResults(PAGINA).getResultList().stream()
                .map(r -> new EmpresaOpcion((UUID) r[0], (String) r[1])).toList();
        long total = em.createQuery("select count(e) " + where, Long.class).setParameter("q", term).getSingleResult();
        return pagina(rows, page, total);
    }

    Pagina<Sede> sedes(String q, UUID empresa, int page) {
        var term = termino(q);
        String where = SEDE + " and (lower(e.nombre) like :q escape '!' or lower(s.nombre) like :q escape '!')";
        if (empresa != null) where += " and e.id = :empresa";
        var rows = em.createQuery("select s.id, s.empresaId, e.nombre, s.nombre " + where + " order by e.nombre, s.nombre, s.id", Object[].class)
                .setParameter("q", term).setFirstResult(offset(page)).setMaxResults(PAGINA);
        var total = em.createQuery("select count(s) " + where, Long.class).setParameter("q", term);
        if (empresa != null) {
            rows.setParameter("empresa", empresa);
            total.setParameter("empresa", empresa);
        }
        return pagina(rows.getResultList().stream().map(Estudios::sede).toList(), page, total.getSingleResult());
    }

    List<Producto> productos(Collection<UUID> sucursales) {
        var encontrados = em.createQuery("""
                select a.id, a.nombre, s.id from CoberturaSucursal c
                join AsignacionCatalogo ac on ac.id = c.asignacionId
                join Articulo a on a.id = ac.articuloId
                join Sucursal s on s.id = c.sucursalId
                join Empresa e on e.id = s.empresaId
                where s.id in :sedes and s.activa = true and e.activa = true
                  and c.activa = true and ac.activa = true and a.activo = true
                order by a.nombre, a.id, s.id
                """, Object[].class).setParameter("sedes", sucursales).getResultList();
        var porProducto = new LinkedHashMap<UUID, Producto>();
        for (var fila : encontrados) {
            UUID id = (UUID) fila[0];
            porProducto.computeIfAbsent(id, key -> new Producto(key, (String) fila[1], new LinkedHashSet<>()))
                    .sucursales().add((UUID) fila[2]);
        }
        return List.copyOf(porProducto.values());
    }

    List<Tipo> tipos() {
        return em.createQuery("""
                select t.id, t.nombre, t.formato from EntradaCatalogo t
                where t.grupo = 'tipo_pregunta' and t.activo = true order by t.nombre
                """, Object[].class).getResultList().stream()
                .map(r -> new Tipo((UUID) r[0], (String) r[1], r[2].toString())).toList();
    }

    @Transactional
    Ficha crear(Authentication auth, EstudiosController.Crear input) {
        var ids = new HashSet<>(input.sucursales());
        var sedes = em.createQuery("select s.id, s.empresaId, e.nombre, s.nombre " + SEDE
                    + " and s.id in :sedes order by e.nombre, s.nombre, s.id", Object[].class)
                .setParameter("sedes", ids).getResultList().stream().map(Estudios::sede).toList();
        if (sedes.size() != input.sucursales().size()) throw invalido("Selecciona sucursales activas y evita duplicados.");
        var elegidos = new HashSet<>(input.productos());
        var productos = productos(ids).stream().filter(p -> elegidos.contains(p.id())).toList();
        if (productos.size() != input.productos().size()) throw invalido("Selecciona artículos disponibles en las sucursales y evita duplicados.");
        if (input.totalPreguntas() != input.preguntas().size()) throw invalido("Completa el número de preguntas indicado.");
        var tipos = tipos();
        var preguntas = new ArrayList<Estudio.Pregunta>();
        for (var p : input.preguntas()) {
            if (p.productoId() != null && !elegidos.contains(p.productoId())) throw invalido("Una pregunta apunta a un artículo fuera del estudio.");
            var tipo = tipos.stream().filter(t -> t.id().equals(p.tipoId())).findFirst()
                    .orElseThrow(() -> invalido("Elige un tipo de pregunta activo."));
            var opciones = p.opciones().stream().map(String::strip).toList();
            if (seleccion(tipo.formato()) && (opciones.size() < 2
                    || opciones.stream().map(o -> o.toLowerCase(Locale.ROOT)).distinct().count() != opciones.size()))
                throw invalido("Cada pregunta de selección requiere al menos dos opciones distintas.");
            if (!seleccion(tipo.formato()) && !opciones.isEmpty()) throw invalido("Las preguntas abiertas no llevan opciones.");
            preguntas.add(new Estudio.Pregunta(UUID.randomUUID(), p.productoId(), tipo.id(), tipo.nombre(), tipo.formato(), p.texto().strip(), opciones));
        }
        var estudio = new Estudio();
        estudio.titulo = input.titulo().strip();
        estudio.descripcion = input.descripcion().strip();
        estudio.creadorId = cuenta(auth);
        estudio.sucursales = ids;
        estudio.cuestionario = new Estudio.Cuestionario(sedes, productos, preguntas);
        for (var sede : sedes) {
            if (preguntas(estudio, sede.id()).isEmpty()) throw invalido("Agrega al menos una pregunta aplicable a cada sucursal.");
        }
        em.persist(estudio);
        return ficha(estudio, sedes);
    }

    Detalle detalle(Authentication auth, UUID id, UUID sucursal, UUID contextoId) {
        var e = buscar(id);
        var visibles = visibles(auth, e, contexto(auth, contextoId));
        if (visibles.isEmpty() || (!e.activo && !tiene(auth, GESTIONAR) && !tiene(auth, EMPRESA))) throw noEncontrado();
        if (sucursal != null) exigirSede(visibles, sucursal);
        boolean global = sucursal == null && tiene(auth, GESTIONAR);
        var preguntas = global ? e.cuestionario.preguntas() : sucursal == null ? List.<Estudio.Pregunta>of() : preguntas(e, sucursal);
        var idsVisibles = visibles.stream().map(Sede::id).toList();
        var productos = e.cuestionario.productos().stream()
                .filter(p -> global || (sucursal == null ? !Collections.disjoint(p.sucursales(), idsVisibles) : p.sucursales().contains(sucursal)))
                .map(p -> new Producto(p.id(), p.nombre(), p.sucursales().stream()
                        .filter(s -> sucursal == null ? idsVisibles.contains(s) : sucursal.equals(s)).collect(java.util.stream.Collectors.toSet())))
                .toList();
        boolean respondido = sucursal != null && tiene(auth, RESPONDER) && respondido(e.id, sucursal, cuenta(auth));
        return new Detalle(ficha(e, sucursal == null ? visibles : visibles.stream().filter(s -> s.id().equals(sucursal)).toList()),
                productos, preguntas, respondido);
    }

    @Transactional
    void estado(UUID id, boolean activo) {
        var e = em.find(Estudio.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (e == null) throw noEncontrado();
        e.activo = activo;
    }

    @Transactional
    void responder(Authentication auth, UUID id, EstudiosController.Respuesta input, UUID contextoId) {
        var e = em.find(Estudio.class, id, LockModeType.PESSIMISTIC_READ);
        if (e == null || !e.activo) throw noEncontrado();
        var activas = sucursalesActivas(e.sucursales);
        if (!activas.contains(input.sucursalId())) throw noEncontrado();
        if (tiene(auth, EMPRESA) && !tiene(auth, GESTIONAR)) exigirSede(visibles(auth, e, contexto(auth, contextoId)), input.sucursalId());
        if (respondido(id, input.sucursalId(), cuenta(auth))) throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya enviaste una respuesta para esta sucursal.");
        var preguntas = preguntas(e, input.sucursalId());
        var valores = new HashMap<UUID, List<String>>();
        for (var valor : input.respuestas()) {
            if (valores.putIfAbsent(valor.preguntaId(), valor.valores().stream().map(String::strip).toList()) != null)
                throw invalido("Hay preguntas respondidas más de una vez.");
        }
        if (valores.size() != preguntas.size()) throw invalido("Contesta todas las preguntas de esta sucursal.");
        var r = new EstudioRespuesta();
        r.estudioId = id;
        r.sucursalId = input.sucursalId();
        r.cuentaId = cuenta(auth);
        r.valores = preguntas.stream().map(p -> new EstudioRespuesta.Valor(p.id(), validar(p, valores.get(p.id())))).toList();
        em.persist(r);
    }

    Resultados resultados(Authentication auth, UUID id, UUID sucursal, int page, UUID contextoId) {
        var e = buscar(id);
        exigirSede(visibles(auth, e, contexto(auth, contextoId)), sucursal);
        String where = " where r.estudioId = :id and r.sucursalId = :sucursal";
        var preguntas = preguntas(e, sucursal);
        var resumen = new LinkedHashMap<UUID, Acumulado>();
        for (var pregunta : preguntas) resumen.put(pregunta.id(), new Acumulado(pregunta));
        long total = 0;
        try (var respuestas = em.createQuery("select r from EstudioRespuesta r" + where, EstudioRespuesta.class)
                .setParameter("id", id).setParameter("sucursal", sucursal).getResultStream()) {
            var iterator = respuestas.iterator();
            while (iterator.hasNext()) {
                var respuesta = iterator.next();
                for (var valor : respuesta.valores) resumen.get(valor.preguntaId()).agregar(valor.valores());
                total++;
                em.detach(respuesta);
            }
        }
        var filas = em.createQuery("select r from EstudioRespuesta r" + where + " order by r.creada desc, r.id", EstudioRespuesta.class)
                .setParameter("id", id).setParameter("sucursal", sucursal).setFirstResult(offset(page)).setMaxResults(PAGINA)
                .getResultList().stream().map(r -> new Participacion(r.creada, r.valores)).toList();
        return new Resultados(total, resumen.values().stream().map(Acumulado::vista).toList(), pagina(filas, page, total));
    }

    private Vinculo contexto(Authentication auth, UUID id) {
        return !tiene(auth, GESTIONAR) && tiene(auth, EMPRESA) ? accesos.contexto(cuenta(auth), id) : null;
    }

    private static String filtroContexto(Vinculo contexto) {
        if (contexto == null) return "";
        return " and s.empresaId = :contextoEmpresa" + (contexto.sucursalId() == null ? "" : " and s.id = :contextoSucursal");
    }

    private static void bindContexto(jakarta.persistence.Query query, Vinculo contexto) {
        if (contexto == null) return;
        query.setParameter("contextoEmpresa", contexto.empresaId());
        if (contexto.sucursalId() != null) query.setParameter("contextoSucursal", contexto.sucursalId());
    }

    private List<Sede> visibles(Authentication auth, Estudio e, Vinculo contexto) {
        if (tiene(auth, GESTIONAR)) return e.cuestionario.sedes();
        Collection<UUID> ids;
        if (tiene(auth, EMPRESA)) {
            var query = em.createQuery("select s.id from Sucursal s where s.id in :ids and " + VINCULO + filtroContexto(contexto), UUID.class)
                    .setParameter("ids", e.sucursales).setParameter("cuenta", cuenta(auth));
            bindContexto(query, contexto);
            ids = query.getResultList();
        } else {
            ids = sucursalesActivas(e.sucursales);
        }
        return e.cuestionario.sedes().stream().filter(s -> ids.contains(s.id())).toList();
    }

    private List<UUID> sucursalesActivas(Set<UUID> ids) {
        return em.createQuery("select s.id " + SEDE + " and s.id in :ids", UUID.class)
                .setParameter("ids", ids).getResultList();
    }

    private static List<Estudio.Pregunta> preguntas(Estudio e, UUID sucursal) {
        var disponibles = new HashSet<UUID>();
        for (var p : e.cuestionario.productos()) if (p.sucursales().contains(sucursal)) disponibles.add(p.id());
        return e.cuestionario.preguntas().stream().filter(p -> p.productoId() == null || disponibles.contains(p.productoId())).toList();
    }

    private boolean respondido(UUID id, UUID sucursal, UUID cuenta) {
        return em.createQuery("select count(r) from EstudioRespuesta r where r.estudioId = :id and r.sucursalId = :sucursal and r.cuentaId = :cuenta", Long.class)
                .setParameter("id", id).setParameter("sucursal", sucursal).setParameter("cuenta", cuenta).getSingleResult() > 0;
    }

    private static List<String> validar(Estudio.Pregunta p, List<String> valores) {
        if (valores == null || (!p.formato().equals("SELECCION_MULTIPLE") && valores.size() != 1))
            throw invalido("Hay respuestas incompletas o con formato incorrecto.");
        if (seleccion(p.formato()) && (!p.opciones().containsAll(valores) || new HashSet<>(valores).size() != valores.size()))
            throw invalido("Elige opciones válidas y evita duplicados.");
        if (numerico(p.formato())) {
            String dato = valores.getFirst();
            if (!dato.matches("-?[0-9]{1,12}(\\.[0-9]{1,4})?")) throw invalido("Escribe un número válido.");
            var numero = new BigDecimal(dato);
            if (p.formato().equals("PRECIO") && (numero.signum() < 0 || numero.scale() > 2))
                throw invalido("Escribe un importe positivo o cero, con hasta dos decimales.");
        }
        return valores;
    }

    private static boolean seleccion(String formato) { return formato.startsWith("SELECCION_"); }
    private static boolean numerico(String formato) { return formato.equals("NUMERO") || formato.equals("PRECIO"); }

    private Estudio buscar(UUID id) {
        var e = em.find(Estudio.class, id);
        if (e == null) throw noEncontrado();
        return e;
    }

    private static void exigirSede(List<Sede> list, UUID id) {
        if (list.stream().noneMatch(s -> s.id().equals(id))) throw noEncontrado();
    }

    private static Ficha ficha(Estudio e, List<Sede> sedes) {
        int preguntas = (int) sedes.stream().flatMap(sede -> preguntas(e, sede.id()).stream()).map(Estudio.Pregunta::id).distinct().count();
        return new Ficha(e.id, e.titulo, e.descripcion, e.activo, e.creado, sedes, preguntas);
    }
    private static Sede sede(Object[] r) { return new Sede((UUID) r[0], (UUID) r[1], (String) r[2], (String) r[3]); }
    private static String termino(String q) {
        return "%" + q.strip().toLowerCase(Locale.ROOT).replace("!", "!!").replace("_", "!_").replace("%", "!%") + "%";
    }
    private static int offset(int page) { return Math.min(page, Integer.MAX_VALUE / PAGINA) * PAGINA; }
    private static <T> Pagina<T> pagina(List<T> filas, int page, long total) {
        return new Pagina<>(filas, page, (int) Math.ceil(total / (double) PAGINA));
    }
    private static UUID cuenta(Authentication auth) { return UUID.fromString(auth.getName()); }
    private static boolean tiene(Authentication auth, String permission) { return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(permission)); }
    private static ResponseStatusException invalido(String msg) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg); }
    private static ResponseStatusException noEncontrado() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Estudio o sucursal no disponible."); }

    record Sede(UUID id, UUID empresaId, String empresa, String sucursal) {}
    record EmpresaOpcion(UUID id, String nombre) {}
    record Producto(UUID id, String nombre, Set<UUID> sucursales) {}
    record Tipo(UUID id, String nombre, String formato) {}
    record Pagina<T>(List<T> items, int page, int totalPages) {}
    record Ficha(UUID id, String titulo, String descripcion, boolean activo, OffsetDateTime creado, List<Sede> sucursales, int totalPreguntas) {}
    record Detalle(Ficha ficha, List<Producto> productos, List<Estudio.Pregunta> preguntas, boolean respondido) {}
    record Participacion(OffsetDateTime fecha, List<EstudioRespuesta.Valor> respuestas) {}
    record Resultados(long total, List<Resumen> preguntas, Pagina<Participacion> participaciones) {}
    record Resumen(UUID preguntaId, long respuestas, Map<String, Long> opciones, BigDecimal promedio) {}

    private static final class Acumulado {
        private final Estudio.Pregunta pregunta;
        private final Map<String, Long> opciones = new LinkedHashMap<>();
        private BigDecimal suma = BigDecimal.ZERO;
        private long total;

        Acumulado(Estudio.Pregunta pregunta) {
            this.pregunta = pregunta;
            pregunta.opciones().forEach(opcion -> opciones.put(opcion, 0L));
        }

        void agregar(List<String> valores) {
            total++;
            if (seleccion(pregunta.formato())) valores.forEach(v -> opciones.merge(v, 1L, Long::sum));
            if (numerico(pregunta.formato())) suma = suma.add(new BigDecimal(valores.getFirst()));
        }

        Resumen vista() {
            var promedio = total > 0 && numerico(pregunta.formato())
                    ? suma.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP) : null;
            return new Resumen(pregunta.id(), total, opciones, promedio);
        }
    }
}
