package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

record DatosArticulo(
        @NotBlank @Size(max = 160) String nombre,
        @NotNull TipoArticulo tipo,
        @NotBlank @Size(max = 2000) String descripcion,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal precio,
        @Size(max = 20) Set<@NotBlank @Size(max = 48) String> etiquetas,
        @Size(max = 2796204) String imagen,
        Boolean quitarImagen,
        @Size(max = 50) List<@NotNull @Valid DatosAsignacion> asignaciones,
        @Size(max = 500) List<@NotNull @Valid DatosCobertura> sucursales,
        Boolean asignarDespues) {}

record DatosAsignacion(@NotNull UUID empresaId,
        @NotNull @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal precio,
        @Size(max = 20) Set<@NotBlank @Size(max = 48) String> etiquetas,
        @Size(max = 500) List<@NotNull @Valid DatosCobertura> sucursales) {}

record EstadoCatalogo(@NotNull Boolean activo) {}
record VinculoCuenta(@NotBlank @Email @Size(max = 254) String correo, @NotNull UUID empresaId, UUID sucursalId) {}
record EmpresaCatalogo(UUID id, String nombre, boolean activa) {}
record ContextoCatalogo(UUID id, EmpresaCatalogo empresa, SucursalVista sucursal) {}
record AlcanceCatalogo(boolean general, EmpresaCatalogo empresa, SucursalVista sucursal, UUID contexto, List<ContextoCatalogo> contextos) {}
record ArticuloVista(UUID id, String nombre, TipoArticulo tipo, String descripcion, BigDecimal precio,
        boolean activo, Instant creado, boolean imagen, Set<String> etiquetas, List<String> empresas, int totalEmpresas) {}
record AsignacionVista(UUID id, UUID empresaId, String empresa, BigDecimal precio, boolean activa, Set<String> etiquetas, List<CoberturaVista> sucursales) {}
record PrecioVista(BigDecimal precio, Instant registrado) {}
record PaginaCatalogo<T>(List<T> items, int page, int totalPages) {}

record EtiquetaVista(String nombre, long registros) {}

record DatosSucursal(@NotBlank @Size(max = 160) String nombre, @NotBlank @Size(max = 80) String pais,
        @NotBlank @Size(max = 100) String estado, @Size(max = 250) String direccion) {}
record SucursalVista(UUID id, UUID empresaId, String nombre, String pais, String estado, String direccion,
                     boolean activa, String tipoEstablecimiento) {}
record DatosCobertura(@NotNull UUID sucursalId, @NotNull Boolean activa,
        @DecimalMin("0") @Digits(integer = 12, fraction = 2) BigDecimal precio,
        @Size(max = 20) Set<@NotBlank @Size(max = 48) String> etiquetas) {}
record CoberturaVista(UUID sucursalId, String nombre, boolean activa, BigDecimal precio,
        boolean precioPropio, Set<String> etiquetas, boolean etiquetasPropias) {}

record LoteAsignaciones(@NotEmpty @Size(max = 50) List<@NotNull @Valid DatosAsignacion> empresas) {}
