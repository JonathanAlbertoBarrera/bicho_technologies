package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotNull;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class AccesosEmpresa {
    private final EntityManager em;
    public AccesosEmpresa(EntityManager em) { this.em = em; }

    List<EmpresaCuenta> registros(UUID cuenta) {
        return em.createQuery("from EmpresaCuenta c where c.cuentaId = :cuenta order by c.empresaId, c.sucursalId, c.id", EmpresaCuenta.class)
                .setParameter("cuenta", cuenta).getResultList();
    }

    public Vinculo contexto(UUID cuenta, UUID id) {
        if (id == null) {
            return em.createQuery("""
                    select c from EmpresaCuenta c join Empresa e on e.id = c.empresaId
                    left join Sucursal s on s.id = c.sucursalId
                    where c.cuentaId = :cuenta
                    order by case when e.activa = true and (c.sucursalId is null or s.activa = true) then 0 else 1 end,
                        c.empresaId, c.sucursalId, c.id
                    """, EmpresaCuenta.class).setParameter("cuenta", cuenta).setMaxResults(1).getResultList().stream()
                    .map(c -> new Vinculo(c.empresaId, c.sucursalId)).findFirst().orElse(null);
        }
        var acceso = em.find(EmpresaCuenta.class, id);
        if (acceso == null || !cuenta.equals(acceso.cuentaId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El contexto no pertenece a tu cuenta.");
        }
        return new Vinculo(acceso.empresaId, acceso.sucursalId);
    }

    public List<VinculoVista> consultar(UUID cuenta) {
        return em.createQuery("select new " + VinculoVista.class.getName()
                + "(c.empresaId, e.nombre, c.sucursalId) from EmpresaCuenta c, Empresa e"
                + " where c.cuentaId = :cuenta and e.id = c.empresaId order by e.nombre, c.sucursalId", VinculoVista.class)
                .setParameter("cuenta", cuenta).getResultList();
    }

    @Transactional
    public void reemplazar(UUID cuenta, List<Vinculo> entradas) {
        boolean sucursales = !entradas.isEmpty() && entradas.getFirst().sucursalId() != null;
        var unicos = new HashSet<Vinculo>();
        for (var entrada : entradas) {
            if ((entrada.sucursalId() != null) != sucursales || !unicos.add(entrada))
                throw invalid("Selecciona un único nivel de acceso y evita empresas o sucursales duplicadas.");
            if (em.createQuery("select count(e) from Empresa e where e.id = :id and e.activa = true", Long.class)
                    .setParameter("id", entrada.empresaId()).getSingleResult() == 0)
                throw invalid("Una de las empresas seleccionadas no está activa o no existe.");
            if (entrada.sucursalId() != null) {
                var sucursal = em.find(Sucursal.class, entrada.sucursalId());
                if (sucursal == null || !sucursal.activa || !sucursal.empresaId.equals(entrada.empresaId()))
                    throw invalid("La sucursal seleccionada debe estar activa y pertenecer a la empresa.");
            }
        }
        var actuales = registros(cuenta);
        var porCrear = new HashSet<>(unicos);
        for (var actual : actuales) {
            if (!porCrear.remove(new Vinculo(actual.empresaId, actual.sucursalId))) em.remove(actual);
        }
        for (var entrada : porCrear) {
            var acceso = new EmpresaCuenta();
            acceso.cuentaId = cuenta;
            acceso.empresaId = entrada.empresaId();
            acceso.sucursalId = entrada.sucursalId();
            em.persist(acceso);
        }
    }

    private static ResponseStatusException invalid(String reason) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, reason);
    }

    public record Vinculo(@NotNull UUID empresaId, UUID sucursalId) {}
    public record VinculoVista(UUID empresaId, String empresa, UUID sucursalId) {}
}
