package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

enum TipoArticulo { PRODUCTO, SERVICIO }

@Entity
@Table(name = "catalogo_articulo")
class Articulo {
    @Id UUID id = UUID.randomUUID();
    String nombre;
    @Enumerated(EnumType.STRING) TipoArticulo tipo;
    String descripcion;
    BigDecimal precio;
    boolean activo = true;
    Instant creado = Instant.now();
    @Column(name = "imagen_id") UUID imagenId;
    @ElementCollection
    @CollectionTable(name = "catalogo_etiqueta", joinColumns = @JoinColumn(name = "articulo_id"))
    @Column(name = "etiqueta") Set<String> etiquetas = new LinkedHashSet<>();
}

@Entity
@Table(name = "catalogo_asignacion")
class AsignacionCatalogo {
    @Id UUID id = UUID.randomUUID();
    UUID articuloId;
    UUID empresaId;
    BigDecimal precio;
    boolean activa = true;
    @ElementCollection
    @CollectionTable(name = "catalogo_asignacion_etiqueta", joinColumns = @JoinColumn(name = "asignacion_id"))
    @Column(name = "etiqueta") Set<String> etiquetas = new LinkedHashSet<>();
}

@Entity
@Table(name = "catalogo_acceso_empresa")
class EmpresaCuenta {
    @Id UUID id = UUID.randomUUID();
    UUID cuentaId;
    UUID empresaId;
    UUID sucursalId;
}

@Entity
@Table(name = "catalogo_precio_historial")
class PrecioCatalogo {
    @Id UUID id = UUID.randomUUID();
    UUID articuloId;
    UUID asignacionId;
    UUID coberturaId;
    UUID cuentaId;
    BigDecimal precio;
    Instant registrado = Instant.now();
}

@Entity
@Table(name = "catalogo_imagen")
class ImagenCatalogo {
    @Id UUID id = UUID.randomUUID();
    String mime;
    byte[] contenido;
    String bucket;
    String region;
}

@Entity
@Table(name = "empresa_sucursal")
class Sucursal {
    @Id UUID id = UUID.randomUUID();
    UUID empresaId;
    String nombre;
    String pais;
    String estado;
    String direccion;
    boolean activa = true;
}

@Entity
@Table(name = "catalogo_sucursal")
class CoberturaSucursal {
    @Id UUID id = UUID.randomUUID();
    UUID asignacionId;
    UUID empresaId;
    UUID sucursalId;
    BigDecimal precio;
    boolean etiquetasPropias;
    boolean activa = true;
    @ElementCollection
    @CollectionTable(name = "catalogo_sucursal_etiqueta", joinColumns = @JoinColumn(name = "cobertura_id"))
    @Column(name = "etiqueta") Set<String> etiquetas = new LinkedHashSet<>();
}
