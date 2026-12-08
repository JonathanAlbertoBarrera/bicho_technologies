package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class Sucursales {
    private final EntityManager em;
    public Sucursales(EntityManager em) { this.em = em; }

    List<SucursalVista> listar(UUID empresaId) {
        var tipo = tipoEstablecimiento(empresaId);
        return em.createQuery("from Sucursal s where s.empresaId = :id order by s.nombre, s.id", Sucursal.class)
                .setParameter("id", empresaId).getResultList().stream().map(sucursal -> vista(sucursal, tipo)).toList();
    }

    @Transactional
    public void crearEnAlta(UUID empresaId, String nombre, String pais, String estado, String direccion) {
        guardar(empresaId, null, new DatosSucursal(nombre, pais, estado, direccion));
    }

    @Transactional
    SucursalVista guardar(UUID empresaId, UUID id, DatosSucursal input) {
        var sucursal = id == null ? new Sucursal() : encontrar(empresaId, id);
        sucursal.empresaId = empresaId;
        em.createQuery("select e from Empresa e where e.id = :id", Object.class).setParameter("id", empresaId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE).getResultList().stream().findFirst().orElseThrow(Sucursales::noEncontrada);
        String nombreEmpresa = em.createQuery("select e.nombre from Empresa e where e.id = :id", String.class)
                .setParameter("id", empresaId).getSingleResult();
        var nombre = input.nombre().strip();
        if (nombre.equalsIgnoreCase(nombreEmpresa)) {
            int numero = 1;
            do {
                var sufijo = " - sucursal " + numero++;
                nombre = nombreEmpresa.substring(0, Math.min(nombreEmpresa.length(), 160 - sufijo.length())).stripTrailing() + sufijo;
            } while (existe(empresaId, sucursal.id, nombre));
        }
        sucursal.nombre = nombre;
        sucursal.pais = input.pais().strip();
        sucursal.estado = input.estado().strip();
        sucursal.direccion = input.direccion() == null || input.direccion().isBlank() ? null : input.direccion().strip();
        if (id == null) em.persist(sucursal);
        return vista(sucursal);
    }

    @Transactional
    SucursalVista estado(UUID empresaId, UUID id, boolean activa) {
        var sucursal = encontrar(empresaId, id);
        sucursal.activa = activa;
        return vista(sucursal);
    }

    Sucursal encontrar(UUID empresaId, UUID id) {
        var result = em.find(Sucursal.class, id);
        if (result == null || !empresaId.equals(result.empresaId)) throw noEncontrada();
        return result;
    }

    private boolean existe(UUID empresa, UUID id, String nombre) {
        return em.createQuery("select count(s) from Sucursal s where s.empresaId = :empresa and s.id <> :id and lower(s.nombre) = lower(:nombre)", Long.class)
                .setParameter("empresa", empresa).setParameter("id", id).setParameter("nombre", nombre).getSingleResult() > 0;
    }

    SucursalVista vista(Sucursal sucursal) {
        return vista(sucursal, tipoEstablecimiento(sucursal.empresaId));
    }

    private static SucursalVista vista(Sucursal s, String tipo) {
        return new SucursalVista(s.id, s.empresaId, s.nombre, s.pais, s.estado, s.direccion, s.activa, tipo);
    }

    private String tipoEstablecimiento(UUID empresaId) {
        return em.createQuery("""
                select t.nombre from Empresa e join EntradaCatalogo t on t.id = e.tipoEstablecimientoId
                where e.id = :id
                """, String.class).setParameter("id", empresaId).getResultList().stream().findFirst().orElse(null);
    }

    private static ResponseStatusException noEncontrada() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la empresa o la sucursal.");
    }
}
