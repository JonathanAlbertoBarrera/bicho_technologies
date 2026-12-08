package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.empresas;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "empresa")
class Empresa {
    @Id UUID id;
    @Column(nullable = false, length = 160) String nombre;
    boolean activa;
    @Column(name = "tipo_establecimiento_id") UUID tipoEstablecimientoId;
    @Column(name = "created_at", nullable = false) OffsetDateTime createdAt;
    @Column(name = "updated_at", nullable = false) OffsetDateTime updatedAt;
    @Version long version;

    protected Empresa() {}

    Empresa(String nombre) {
        this.id = UUID.randomUUID();
        this.nombre = nombre.strip();
        this.activa = true;
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = createdAt;
    }
}
