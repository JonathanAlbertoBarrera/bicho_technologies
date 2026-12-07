package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.empresas;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

interface EmpresaRepository extends Repository<Empresa, UUID> {
    Page<Empresa> findAll(Pageable pageable);
    Page<Empresa> findByActiva(boolean activa, Pageable pageable);
    Page<Empresa> findByNombreContainingIgnoreCase(String nombre, Pageable pageable);
    Page<Empresa> findByActivaAndNombreContainingIgnoreCase(boolean activa, String nombre, Pageable pageable);
    java.util.Optional<Empresa> findById(UUID id);
    Empresa save(Empresa empresa);
}
