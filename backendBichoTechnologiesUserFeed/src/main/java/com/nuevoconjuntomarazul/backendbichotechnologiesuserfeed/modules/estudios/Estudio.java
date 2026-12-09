package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.estudios;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "estudio_mercado")
class Estudio {
    @Id UUID id = UUID.randomUUID();
    String titulo;
    String descripcion;
    UUID creadorId;
    OffsetDateTime creado = OffsetDateTime.now();
    boolean activo = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    Cuestionario cuestionario;

    @ElementCollection
    @CollectionTable(name = "estudio_sucursal", joinColumns = @JoinColumn(name = "estudio_id"))
    @Column(name = "sucursal_id")
    Set<UUID> sucursales;

    record Cuestionario(List<Estudios.Sede> sedes, List<Estudios.Producto> productos, List<Pregunta> preguntas) {}
    record Pregunta(UUID id, UUID productoId, UUID tipoId, String tipo, String formato, String texto, List<String> opciones) {}
}

@Entity
@Table(name = "estudio_respuesta")
class EstudioRespuesta {
    @Id UUID id = UUID.randomUUID();
    UUID estudioId;
    UUID sucursalId;
    UUID cuentaId;
    OffsetDateTime creada = OffsetDateTime.now();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    List<Valor> valores;

    record Valor(UUID preguntaId, List<String> valores) {}
}
