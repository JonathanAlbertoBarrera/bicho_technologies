package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class Catalogo {
    private static final int SIZE = 10;
    private final EntityManager em;
    private final CatalogoImagenes imagenes;
    private final Sucursales sucursales;
    private final AccesosEmpresa accesos;
    private final jakarta.servlet.http.HttpServletRequest request;

    Catalogo(EntityManager em, CatalogoImagenes imagenes, Sucursales sucursales, AccesosEmpresa accesos, jakarta.servlet.http.HttpServletRequest request) {
        this.em = em;
        this.imagenes = imagenes;
        this.sucursales = sucursales;
        this.accesos = accesos;
        this.request = request;
    }

    AlcanceCatalogo alcance(Authentication auth) {
        if (general(auth)) return new AlcanceCatalogo(true, null, null, null, List.of());
        var contextos = accesos.registros(cuenta(auth)).stream().map(v -> new ContextoCatalogo(v.id, empresa(v.empresaId),
                v.sucursalId == null ? null : sucursales.vista(sucursales.encontrar(v.empresaId, v.sucursalId)))).toList();
        String solicitado = request.getParameter("contexto");
        ContextoCatalogo actual;
        if (solicitado != null && !solicitado.isBlank()) {
            actual = contextos.stream().filter(c -> c.id().toString().equals(solicitado)).findFirst().orElseThrow(Catalogo::prohibido);
        } else {
            actual = contextos.stream().filter(c -> c.empresa().activa() && (c.sucursal() == null || c.sucursal().activa()))
                    .findFirst().orElse(contextos.isEmpty() ? null : contextos.getFirst());
        }
        return actual == null ? new AlcanceCatalogo(false, null, null, null, contextos)
                : new AlcanceCatalogo(false, actual.empresa(), actual.sucursal(), actual.id(), contextos);
    }

    List<SucursalVista> sucursales(Authentication auth, UUID empresaId) {
        permitirEmpresa(auth, empresaId);
        var limite = alcance(auth).sucursal();
        return limite == null ? sucursales.listar(empresaId) : List.of(limite);
    }

    List<EmpresaCatalogo> empresas(Authentication auth, String nombre, int page) {
        if (!general(auth)) {
            var propia = alcance(auth).empresa();
            return propia == null ? List.of() : List.of(propia);
        }
        return em.createQuery("select new " + EmpresaCatalogo.class.getName() +
                "(e.id, e.nombre, e.activa) from Empresa e where lower(e.nombre) like :nombre escape '!' order by e.nombre, e.id", EmpresaCatalogo.class)
                .setParameter("nombre", contiene(nombre)).setFirstResult(offset(page)).setMaxResults(SIZE + 1).getResultList();
    }

    PaginaCatalogo<EmpresaCatalogo> paginaEmpresas(Authentication auth, String nombre, int page) {
        var items = empresas(auth, nombre, page);
        if (!general(auth)) return new PaginaCatalogo<>(items, 0, items.isEmpty() ? 0 : 1);
        long total = em.createQuery("select count(e) from Empresa e where lower(e.nombre) like :nombre escape '!'", Long.class)
                .setParameter("nombre", contiene(nombre)).getSingleResult();
        return new PaginaCatalogo<>(items.stream().limit(SIZE).toList(), page, paginas(total));
    }

    PaginaCatalogo<ArticuloVista> listar(Authentication auth, int page, String nombre, TipoArticulo tipo, String etiqueta,
                                       UUID empresaEtiqueta, UUID sucursalEtiqueta, boolean explorarCatalogo) {
        var contexto = alcance(auth);
        if (sucursalEtiqueta != null) {
            if (empresaEtiqueta == null) throw noEncontrado();
            permitirSucursal(auth, empresaEtiqueta, sucursalEtiqueta);
        } else if (empresaEtiqueta != null) permitirNivelEmpresa(auth, empresaEtiqueta);
        String condiciones = " from Articulo a where lower(a.nombre) like :nombre escape '!'"
                + (general(auth) ? "" : " and a.activo = true")
                + (tipo == null ? "" : " and a.tipo = :tipo")
                + (sucursalEtiqueta != null
                        ? " and a.activo = true and exists (select 1 from AsignacionCatalogo x, CoberturaSucursal c, Sucursal s"
                            + " where x.articuloId = a.id and x.empresaId = :empresa and x.activa = true and c.asignacionId = x.id"
                            + " and c.sucursalId = :sucursal and c.activa = true and s.id = c.sucursalId and s.activa = true"
                            + (etiqueta.isBlank() ? ")" : " and ((c.etiquetasPropias = true and :etiqueta member of c.etiquetas)"
                                + " or (c.etiquetasPropias = false and :etiqueta member of x.etiquetas)))")
                        : empresaEtiqueta != null
                        ? " and exists (select 1 from AsignacionCatalogo x where x.articuloId = a.id and x.empresaId = :empresa and x.activa = true"
                            + (etiqueta.isBlank() ? ")" : " and :etiqueta member of x.etiquetas)")
                        : etiqueta.isBlank() ? "" : " and :etiqueta member of a.etiquetas");
        boolean limitado = !contexto.general() && !explorarCatalogo;
        if (limitado) {
            if (contexto.empresa() == null || !contexto.empresa().activa()
                    || (contexto.sucursal() != null && !contexto.sucursal().activa())) {
                return new PaginaCatalogo<>(List.of(), page, 0);
            }
            condiciones += """
                     and exists (select 1 from AsignacionCatalogo cobertura
                       where cobertura.articuloId = a.id and cobertura.empresaId = :contextoEmpresa
                    """ + (contexto.sucursal() == null ? "" : """
                       and exists (select 1 from CoberturaSucursal sede
                         where sede.asignacionId = cobertura.id and sede.sucursalId = :contextoSucursal)
                    """) + ")";
        }
        var rows = em.createQuery("select a" + condiciones + " order by a.creado desc, a.id desc", Articulo.class);
        var count = em.createQuery("select count(a)" + condiciones, Long.class);
        for (var query : List.of(rows, count)) {
            query.setParameter("nombre", contiene(nombre));
            if (empresaEtiqueta != null) query.setParameter("empresa", empresaEtiqueta);
            if (sucursalEtiqueta != null) query.setParameter("sucursal", sucursalEtiqueta);
            if (tipo != null) query.setParameter("tipo", tipo);
            if (!etiqueta.isBlank()) query.setParameter("etiqueta", etiqueta.strip().toLowerCase(Locale.ROOT));
            if (limitado) {
                query.setParameter("contextoEmpresa", contexto.empresa().id());
                if (contexto.sucursal() != null) query.setParameter("contextoSucursal", contexto.sucursal().id());
            }
        }
        var articulos = rows.setFirstResult(offset(page)).setMaxResults(SIZE).getResultList();
        var empresas = empresasDeArticulos(contexto, articulos);
        return new PaginaCatalogo<>(articulos.stream().map(a -> vista(a, empresas.getOrDefault(a.id, List.of()))).toList(),
                page, paginas(count.getSingleResult()));
    }

    List<EtiquetaVista> etiquetasCatalogo(Authentication auth, UUID empresaId, UUID sucursalId, String nombre) {
        if (sucursalId != null) {
            if (empresaId == null) throw noEncontrado();
            permitirSucursal(auth, empresaId, sucursalId);
            return etiquetasSucursal(empresaId, sucursalId, nombre);
        }
        if (empresaId != null) permitirNivelEmpresa(auth, empresaId);
        var fields = "select new " + EtiquetaVista.class.getName() + "(tag, count(tag)) ";
        var condition = empresaId == null
                ? "from Articulo a join a.etiquetas tag where lower(tag) like :nombre escape '!'" + (general(auth) ? "" : " and a.activo = true")
                : "from AsignacionCatalogo a join a.etiquetas tag, Articulo articulo where a.articuloId = articulo.id"
                    + " and a.empresaId = :empresa and a.activa = true and articulo.activo = true and lower(tag) like :nombre escape '!'";
        var query = em.createQuery(fields + condition + " group by tag order by tag", EtiquetaVista.class)
                .setParameter("nombre", contiene(nombre)).setMaxResults(100);
        if (empresaId != null) query.setParameter("empresa", empresaId);
        return query.getResultList();
    }

    private List<EtiquetaVista> etiquetasSucursal(UUID empresaId, UUID sucursalId, String nombre) {
        var suma = new java.util.TreeMap<String, Long>();
        for (boolean propias : List.of(false, true)) {
            String collection = propias ? "CoberturaSucursal c join c.etiquetas tag, AsignacionCatalogo x"
                    : "AsignacionCatalogo x join x.etiquetas tag, CoberturaSucursal c";
            var result = em.createQuery("select new " + EtiquetaVista.class.getName() + "(tag, count(tag)) from " + collection
                    + ", Articulo a, Sucursal s where a.id = x.articuloId and a.activo = true and x.activa = true"
                    + " and x.id = c.asignacionId and c.empresaId = :empresa and c.sucursalId = :sucursal and c.activa = true"
                    + " and s.id = c.sucursalId and s.activa = true and c.etiquetasPropias = :propias"
                    + " and lower(tag) like :nombre escape '!' group by tag order by tag", EtiquetaVista.class)
                    .setParameter("empresa", empresaId).setParameter("sucursal", sucursalId).setParameter("propias", propias)
                    .setParameter("nombre", contiene(nombre)).setMaxResults(100).getResultList();
            result.forEach(tag -> suma.merge(tag.nombre(), tag.registros(), Long::sum));
        }
        return suma.entrySet().stream().limit(100).map(entry -> new EtiquetaVista(entry.getKey(), entry.getValue())).toList();
    }

    @Transactional
    ArticuloVista crear(Authentication auth, DatosArticulo input) {
        boolean esGeneral = general(auth);
        var propia = esGeneral ? null : empresaPropia(auth);
        var asignaciones = input.asignaciones() == null ? List.<DatosAsignacion>of() : input.asignaciones();
        if (!esGeneral && !asignaciones.isEmpty()) throw prohibido();
        if (asignaciones.stream().map(DatosAsignacion::empresaId).distinct().count() != asignaciones.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona cada empresa una sola vez.");
        var sucursalPropia = propia == null ? null : alcance(auth).sucursal();
        boolean despues = Boolean.TRUE.equals(input.asignarDespues());
        if (despues && (!asignaciones.isEmpty() || tieneSucursal(input.sucursales())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige si quieres asignar ahora o después.");
        if (!despues && (esGeneral && (asignaciones.isEmpty() || asignaciones.stream().anyMatch(a -> !tieneSucursal(a.sucursales())))
                || !esGeneral && sucursalPropia == null && !tieneSucursal(input.sucursales())))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona al menos una sucursal activa en cada empresa.");
        var articulo = new Articulo();
        aplicar(articulo, input);
        em.persist(articulo);
        em.flush();
        if (input.imagen() != null) articulo.imagenId = imagenes.guardar(input.imagen());
        historial(articulo.id, null, cuenta(auth), articulo.precio);
        if (despues) return vista(articulo);
        if (propia != null) {
            if (sucursalPropia == null) guardarAsignacion(auth, articulo, new DatosAsignacion(propia.id(), input.precio(), input.etiquetas(), input.sucursales()));
            else guardarSucursal(auth, articulo.id, propia.id(), new DatosCobertura(sucursalPropia.id(), true, input.precio(), input.etiquetas()));
        } else for (var asignacion : asignaciones) guardarAsignacion(auth, articulo, asignacion);
        return vista(articulo);
    }

    @Transactional
    ArticuloVista modificar(Authentication auth, UUID id, DatosArticulo input) {
        gestionar(auth);
        var articulo = articulo(id, true);
        var previo = articulo.precio;
        aplicar(articulo, input);
        em.flush();
        if (input.imagen() != null || Boolean.TRUE.equals(input.quitarImagen())) {
            var anterior = articulo.imagenId;
            articulo.imagenId = input.imagen() == null ? null : imagenes.guardar(input.imagen());
            imagenes.retirar(anterior);
        }
        if (previo.compareTo(articulo.precio) != 0) historial(id, null, cuenta(auth), articulo.precio);
        return vista(articulo);
    }

    @Transactional
    ArticuloVista estado(Authentication auth, UUID id, boolean activo) {
        gestionar(auth);
        var articulo = articulo(id, true);
        articulo.activo = activo;
        return vista(articulo);
    }

    List<AsignacionVista> asignaciones(Authentication auth, UUID articuloId) {
        articuloVisible(auth, articuloId);
        UUID empresaId = general(auth) ? null : empresaPropia(auth).id();
        var query = em.createQuery("select a from AsignacionCatalogo a where a.articuloId = :articulo"
                + (empresaId == null ? "" : " and a.empresaId = :empresa") + " order by a.empresaId", AsignacionCatalogo.class)
                .setParameter("articulo", articuloId);
        if (empresaId != null) query.setParameter("empresa", empresaId);
        var limitada = alcance(auth).sucursal();
        return query.getResultList().stream().map(a -> vista(a, limitada))
                .filter(a -> limitada == null || !a.sucursales().isEmpty()).toList();
    }

    @Transactional
    List<AsignacionVista> asignarLote(Authentication auth, UUID articuloId, LoteAsignaciones input) {
        var articulo = articulo(articuloId, true);
        var ids = new java.util.HashSet<UUID>();
        for (var empresa : input.empresas()) {
            permitirNivelEmpresa(auth, empresa.empresaId());
            if (!ids.add(empresa.empresaId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona cada empresa una sola vez.");
        }
        return input.empresas().stream().map(empresa -> guardarAsignacion(auth, articulo, empresa)).toList();
    }

    @Transactional
    AsignacionVista asignar(Authentication auth, UUID articuloId, DatosAsignacion input) {
        permitirNivelEmpresa(auth, input.empresaId());
        return guardarAsignacion(auth, articulo(articuloId, true), input);
    }

    private AsignacionVista guardarAsignacion(Authentication auth, Articulo articulo, DatosAsignacion input) {
        UUID articuloId = articulo.id;
        if (!articulo.activo) throw new ResponseStatusException(HttpStatus.CONFLICT, "El producto o servicio está inactivo.");
        var empresa = empresa(input.empresaId());
        if (!empresa.activa()) throw new ResponseStatusException(HttpStatus.CONFLICT, "La empresa está inactiva.");
        var asignacion = asignacion(articuloId, empresa.id());
        boolean nueva = asignacion == null;
        if (nueva) {
            asignacion = new AsignacionCatalogo();
            asignacion.articuloId = articuloId;
            asignacion.empresaId = empresa.id();
        }
        var precioAnterior = nueva ? input.precio() : asignacion.precio;
        boolean cambioPrecio = nueva || precioAnterior.compareTo(input.precio()) != 0;
        var cambios = input.sucursales() == null ? List.<DatosCobertura>of() : input.sucursales();
        var modificadas = cambios.stream().map(DatosCobertura::sucursalId).collect(Collectors.toSet());
        if (modificadas.size() != cambios.size())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona cada sucursal una sola vez.");
        asignacion.precio = input.precio();
        asignacion.etiquetas.clear();
        asignacion.etiquetas.addAll(etiquetas(input.etiquetas()));
        if (nueva) em.persist(asignacion);
        if (cambioPrecio) {
            historial(articuloId, asignacion.id, cuenta(auth), input.precio());
            if (!nueva) for (var cobertura : coberturas(asignacion.id))
                if (cobertura.activa && cobertura.precio == null && !modificadas.contains(cobertura.sucursalId)) historialSucursal(articuloId, asignacion.id, cobertura.id, cuenta(auth), input.precio());
        }
        for (var cobertura : cambios) actualizarCobertura(auth, articulo, asignacion, cobertura, precioAnterior);
        return vista(asignacion, null);
    }

    @Transactional
    AsignacionVista estadoAsignacion(Authentication auth, UUID articuloId, UUID empresaId, boolean activa) {
        permitirNivelEmpresa(auth, empresaId);
        var articulo = articulo(articuloId, true);
        if (activa && (!articulo.activo || !empresa(empresaId).activa()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El artículo y la empresa deben estar activos.");
        var asignacion = asignacion(articuloId, empresaId);
        if (asignacion == null) throw noEncontrado();
        asignacion.activa = activa;
        return vista(asignacion, null);
    }

    @Transactional
    CoberturaVista guardarSucursal(Authentication auth, UUID articuloId, UUID empresaId, DatosCobertura input) {
        permitirSucursal(auth, empresaId, input.sucursalId());
        var articulo = articulo(articuloId, true);
        if (input.activa() && (!articulo.activo || !empresa(empresaId).activa())) throw prohibido();
        var asignacion = asignacion(articuloId, empresaId);
        if (asignacion == null) {
            if (!input.activa()) throw noEncontrado();
            // A branch-only registration seeds the company with the catalog defaults.
            asignacion = new AsignacionCatalogo();
            asignacion.articuloId = articuloId;
            asignacion.empresaId = empresaId;
            asignacion.precio = articulo.precio;
            asignacion.etiquetas.addAll(articulo.etiquetas);
            em.persist(asignacion);
            historial(articuloId, asignacion.id, cuenta(auth), asignacion.precio);
        }
        if (input.activa() && !asignacion.activa)
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La asignación de la empresa está inactiva.");
        return actualizarCobertura(auth, articulo, asignacion, input, asignacion.precio);
    }

    private CoberturaVista actualizarCobertura(Authentication auth, Articulo articulo, AsignacionCatalogo asignacion, DatosCobertura input, BigDecimal precioEmpresaAnterior) {
        var sucursal = sucursales.encontrar(asignacion.empresaId, input.sucursalId());
        if (input.activa() && !sucursal.activa) throw new ResponseStatusException(HttpStatus.CONFLICT, "La sucursal está inactiva.");
        var cobertura = coberturas(asignacion.id).stream().filter(c -> c.sucursalId.equals(sucursal.id)).findFirst().orElse(null);
        boolean nueva = cobertura == null;
        if (nueva) {
            cobertura = new CoberturaSucursal();
            cobertura.asignacionId = asignacion.id;
            cobertura.empresaId = asignacion.empresaId;
            cobertura.sucursalId = sucursal.id;
        }
        var anterior = cobertura.precio == null ? precioEmpresaAnterior : cobertura.precio;
        var vigente = input.precio() == null ? asignacion.precio : input.precio();
        boolean registrar = input.activa() && (nueva || !cobertura.activa || anterior.compareTo(vigente) != 0);
        cobertura.activa = input.activa();
        cobertura.precio = input.precio();
        cobertura.etiquetasPropias = input.etiquetas() != null;
        cobertura.etiquetas.clear();
        cobertura.etiquetas.addAll(etiquetas(input.etiquetas()));
        if (nueva) em.persist(cobertura);
        if (registrar) historialSucursal(articulo.id, asignacion.id, cobertura.id, cuenta(auth), vigente);
        return vista(cobertura, asignacion, sucursal);
    }

    PaginaCatalogo<PrecioVista> precios(Authentication auth, UUID articuloId, UUID empresaId, UUID sucursalId, int page) {
        articuloVisible(auth, articuloId);
        UUID asignacionId = null;
        UUID coberturaId = null;
        if (sucursalId != null && empresaId == null) throw noEncontrado();
        if (empresaId != null) {
            if (sucursalId == null) permitirNivelEmpresa(auth, empresaId);
            else permitirSucursal(auth, empresaId, sucursalId);
            var asignacion = asignacion(articuloId, empresaId);
            if (asignacion == null) throw noEncontrado();
            asignacionId = asignacion.id;
            if (sucursalId != null) coberturaId = coberturas(asignacionId).stream()
                .filter(c -> c.sucursalId.equals(sucursalId)).findFirst().orElseThrow(Catalogo::noEncontrado).id;
        }
        String condiciones = " from PrecioCatalogo p where p.articuloId = :articulo and "
                + (asignacionId == null ? "p.asignacionId is null" : "p.asignacionId = :asignacion")
                + (coberturaId == null ? " and p.coberturaId is null" : " and p.coberturaId = :cobertura");
        var rows = em.createQuery("select p" + condiciones + " order by p.registrado desc, p.id desc", PrecioCatalogo.class)
                .setParameter("articulo", articuloId);
        var count = em.createQuery("select count(p)" + condiciones, Long.class).setParameter("articulo", articuloId);
        if (asignacionId != null) {
            rows.setParameter("asignacion", asignacionId);
            count.setParameter("asignacion", asignacionId);
        }
        if (coberturaId != null) {
            rows.setParameter("cobertura", coberturaId);
            count.setParameter("cobertura", coberturaId);
        }
        return new PaginaCatalogo<>(rows.setFirstResult(offset(page)).setMaxResults(SIZE).getResultList().stream()
                .map(p -> new PrecioVista(p.precio, p.registrado)).toList(), page, paginas(count.getSingleResult()));
    }

    CatalogoImagenes.Archivo imagen(Authentication auth, UUID id) {
        return imagenes.leer(articuloVisible(auth, id).imagenId);
    }

    @Transactional
    EmpresaCatalogo vincular(VinculoCuenta input) {
        var empresa = empresa(input.empresaId());
        if (input.sucursalId() != null) sucursales.encontrar(empresa.id(), input.sucursalId());
        UUID cuentaId = em.createQuery("select a.id from Account a join a.roles r where a.email = :correo and r.name = 'USER_EMPRESA'", UUID.class)
                .setParameter("correo", input.correo().strip().toLowerCase(Locale.ROOT)).getResultStream().findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró una cuenta con el rol Empresa para ese correo."));
        accesos.reemplazar(cuentaId, List.of(new AccesosEmpresa.Vinculo(empresa.id(), input.sucursalId())));
        return empresa;
    }

    private static boolean tieneSucursal(List<DatosCobertura> sucursales) {
        return sucursales != null && sucursales.stream().anyMatch(row -> Boolean.TRUE.equals(row.activa()));
    }

    private void aplicar(Articulo articulo, DatosArticulo input) {
        articulo.nombre = input.nombre().strip();
        articulo.tipo = input.tipo();
        articulo.descripcion = input.descripcion().strip();
        articulo.precio = input.precio();
        articulo.etiquetas.clear();
        articulo.etiquetas.addAll(etiquetas(input.etiquetas()));
    }

    private void historial(UUID articulo, UUID asignacion, UUID cuenta, BigDecimal precio) {
        historialSucursal(articulo, asignacion, null, cuenta, precio);
    }

    private void historialSucursal(UUID articulo, UUID asignacion, UUID cobertura, UUID cuenta, BigDecimal precio) {
        var registro = new PrecioCatalogo();
        registro.coberturaId = cobertura;
        registro.articuloId = articulo;
        registro.asignacionId = asignacion;
        registro.cuentaId = cuenta;
        registro.precio = precio;
        em.persist(registro);
    }

    private AsignacionCatalogo asignacion(UUID articulo, UUID empresa) {
        return em.createQuery("from AsignacionCatalogo a where a.articuloId = :articulo and a.empresaId = :empresa", AsignacionCatalogo.class)
                .setParameter("articulo", articulo).setParameter("empresa", empresa).getResultStream().findFirst().orElse(null);
    }

    private Articulo articulo(UUID id, boolean lock) {
        var articulo = lock ? em.find(Articulo.class, id, LockModeType.PESSIMISTIC_WRITE) : em.find(Articulo.class, id);
        if (articulo == null) throw noEncontrado();
        return articulo;
    }

    private Articulo articuloVisible(Authentication auth, UUID id) {
        var articulo = articulo(id, false);
        if (!articulo.activo && !general(auth)) throw noEncontrado();
        return articulo;
    }

    private EmpresaCatalogo empresa(UUID id) {
        return em.createQuery("select new " + EmpresaCatalogo.class.getName() +
                "(e.id, e.nombre, e.activa) from Empresa e where e.id = :id", EmpresaCatalogo.class)
                .setParameter("id", id).getResultStream().findFirst().orElseThrow(Catalogo::noEncontrado);
    }

    private EmpresaCatalogo empresaPropia(Authentication auth) {
        var empresa = alcance(auth).empresa();
        if (empresa == null) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Vincula esta cuenta a su empresa antes de asignar artículos.");
        if (!empresa.activa()) throw prohibido();
        return empresa;
    }

    private void permitirNivelEmpresa(Authentication auth, UUID id) {
        permitirEmpresa(auth, id);
        if (alcance(auth).sucursal() != null) throw prohibido();
    }

    private void permitirSucursal(Authentication auth, UUID empresaId, UUID sucursalId) {
        permitirEmpresa(auth, empresaId);
        var limite = alcance(auth).sucursal();
        if (limite != null && (!limite.activa() || !limite.id().equals(sucursalId))) throw prohibido();
    }

    private void permitirEmpresa(Authentication auth, UUID id) {
        if (!general(auth) && !Objects.equals(empresaPropia(auth).id(), id)) throw prohibido();
    }

    private static void gestionar(Authentication auth) {
        if (!general(auth)) throw prohibido();
    }

    private static boolean general(Authentication auth) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("PERM_CATALOGO_GESTIONAR"));
    }

    private static UUID cuenta(Authentication auth) { return UUID.fromString(auth.getName()); }
    private static int offset(int page) { return Math.min(page, Integer.MAX_VALUE / SIZE) * SIZE; }
    private static int paginas(long total) { return (int) Math.min(Integer.MAX_VALUE, (total + SIZE - 1) / SIZE); }
    private static String contiene(String term) {
        return "%" + term.strip().toLowerCase(Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }
    private static Set<String> etiquetas(Set<String> values) {
        return values == null ? Set.of() : values.stream().map(s -> s.strip().toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
    private Map<UUID, List<String>> empresasDeArticulos(AlcanceCatalogo contexto, List<Articulo> filas) {
        if (filas.isEmpty()) return Map.of();
        if (!contexto.general() && contexto.empresa() == null) return Map.of();
        var query = em.createQuery("""
                select x.articuloId, e.nombre from AsignacionCatalogo x join Empresa e on e.id = x.empresaId
                where x.articuloId in :ids
                """ + (contexto.general() ? "" : " and e.id = :empresa\n")
                + (contexto.sucursal() == null ? "" : """
                    and exists (select 1 from CoberturaSucursal c where c.asignacionId = x.id
                        and c.sucursalId = :sucursal)
                    """) + " order by e.nombre, e.id", Object[].class)
                .setParameter("ids", filas.stream().map(a -> a.id).toList());
        if (!contexto.general()) query.setParameter("empresa", contexto.empresa().id());
        if (contexto.sucursal() != null) query.setParameter("sucursal", contexto.sucursal().id());
        var result = new LinkedHashMap<UUID, List<String>>();
        for (var row : query.getResultList()) {
            result.computeIfAbsent((UUID) row[0], id -> new ArrayList<>()).add((String) row[1]);
        }
        return result;
    }

    private ArticuloVista vista(Articulo a) { return vista(a, List.of()); }

    private ArticuloVista vista(Articulo a, List<String> empresas) {
        return new ArticuloVista(a.id, a.nombre, a.tipo, a.descripcion, a.precio, a.activo, a.creado, a.imagenId != null, Set.copyOf(a.etiquetas),
                empresas.stream().limit(3).toList(), empresas.size());
    }
    private List<CoberturaSucursal> coberturas(UUID asignacionId) {
        return em.createQuery("from CoberturaSucursal c where c.asignacionId = :id order by c.sucursalId", CoberturaSucursal.class)
                .setParameter("id", asignacionId).getResultList();
    }

    private AsignacionVista vista(AsignacionCatalogo a, SucursalVista limite) {
        var branches = coberturas(a.id).stream().filter(c -> limite == null || c.sucursalId.equals(limite.id()))
                .map(c -> vista(c, a, sucursales.encontrar(a.empresaId, c.sucursalId))).toList();
        var branch = limite != null && !branches.isEmpty() ? branches.getFirst() : null;
        return new AsignacionVista(a.id, a.empresaId, empresa(a.empresaId).nombre(),
                branch == null ? a.precio : branch.precio(), a.activa,
                branch == null ? Set.copyOf(a.etiquetas) : branch.etiquetas(), branches);
    }

    private CoberturaVista vista(CoberturaSucursal c, AsignacionCatalogo a, Sucursal s) {
        return new CoberturaVista(s.id, s.nombre, c.activa, c.precio == null ? a.precio : c.precio,
                c.precio != null, Set.copyOf(c.etiquetasPropias ? c.etiquetas : a.etiquetas), c.etiquetasPropias);
    }
    private static ResponseStatusException noEncontrado() { return new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado."); }
    private static ResponseStatusException prohibido() { return new ResponseStatusException(HttpStatus.FORBIDDEN, "Tu cuenta no tiene permiso para esta operación."); }
}
