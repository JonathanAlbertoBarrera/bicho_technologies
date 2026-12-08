package com.nuevoconjuntomarazul.backendbichotechnologiesuserfeed.modules.catalogo;

import jakarta.annotation.PreDestroy;
import jakarta.persistence.EntityManager;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Component
class CatalogoImagenes {
    private static final int MAX_BYTES = 2 * 1024 * 1024;
    private final EntityManager em;
    private final String proveedor;
    private final String bucket;
    private final String region;
    private final Map<String, S3Client> clientes = new ConcurrentHashMap<>();

    CatalogoImagenes(EntityManager em, @Value("${bicho.catalogo.imagenes.proveedor:bd}") String proveedor,
            @Value("${bicho.catalogo.imagenes.bucket:}") String bucket,
            @Value("${bicho.catalogo.imagenes.region:}") String region) {
        if (!proveedor.equals("bd") && !proveedor.equals("s3"))
            throw new IllegalArgumentException("El proveedor de imágenes debe ser bd o s3.");
        if (proveedor.equals("s3") && (bucket.isBlank() || region.isBlank()))
            throw new IllegalArgumentException("El almacenamiento S3 requiere bucket y región.");
        this.em = em;
        this.proveedor = proveedor;
        this.bucket = bucket;
        this.region = region;
    }

    UUID guardar(String base64) {
        if (base64.length() > ((MAX_BYTES + 2) / 3) * 4) throw invalida();
        byte[] bytes;
        try { bytes = Base64.getDecoder().decode(base64); }
        catch (IllegalArgumentException exception) { throw invalida(); }
        if (bytes.length > MAX_BYTES) throw invalida();
        var imagen = new ImagenCatalogo();
        imagen.mime = verificar(bytes);
        if (proveedor.equals("s3")) {
            imagen.bucket = bucket;
            imagen.region = region;
            cliente(region).putObject(req -> req.bucket(bucket).key(key(imagen.id)).contentType(imagen.mime),
                    RequestBody.fromBytes(bytes));
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCompletion(int state) {
                    if (state == STATUS_ROLLED_BACK) eliminarObjeto(imagen);
                }
            });
        } else {
            imagen.contenido = bytes;
        }
        em.persist(imagen);
        return imagen.id;
    }

    void retirar(UUID id) {
        if (id == null) return;
        var imagen = em.find(ImagenCatalogo.class, id);
        if (imagen == null) return;
        em.remove(imagen);
        if (imagen.bucket != null) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { eliminarObjeto(imagen); }
            });
        }
    }

    Archivo leer(UUID id) {
        var imagen = id == null ? null : em.find(ImagenCatalogo.class, id);
        if (imagen == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagen no encontrada.");
        byte[] bytes = imagen.contenido;
        if (bytes == null)
            bytes = cliente(imagen.region).getObjectAsBytes(req -> req.bucket(imagen.bucket).key(key(id))).asByteArray();
        return new Archivo(imagen.mime, bytes);
    }

    private static String verificar(byte[] bytes) {
        try (var stream = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            var lectores = ImageIO.getImageReaders(stream);
            if (!lectores.hasNext()) throw invalida();
            var lector = lectores.next();
            try {
                lector.setInput(stream, true, true);
                String formato = lector.getFormatName();
                String mime = switch (formato.toLowerCase(java.util.Locale.ROOT)) {
                    case "png" -> "image/png";
                    case "jpeg" -> "image/jpeg";
                    default -> throw invalida();
                };
                if ((long) lector.getWidth(0) * lector.getHeight(0) > 12_000_000 || lector.read(0) == null)
                    throw invalida();
                return mime;
            } finally { lector.dispose(); }
        } catch (IOException | IllegalArgumentException exception) { throw invalida(); }
    }

    private S3Client cliente(String region) {
        return clientes.computeIfAbsent(region, value -> S3Client.builder().region(Region.of(value)).build());
    }

    private void eliminarObjeto(ImagenCatalogo imagen) {
        try { cliente(imagen.region).deleteObject(req -> req.bucket(imagen.bucket).key(key(imagen.id))); }
        catch (RuntimeException error) {
            LoggerFactory.getLogger(getClass()).warn("No se pudo retirar la imagen de catálogo {}", imagen.id);
        }
    }

    private static String key(UUID id) { return "catalogo/" + id; }

    @PreDestroy void close() { clientes.values().forEach(S3Client::close); }

    private static ResponseStatusException invalida() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usa una imagen PNG o JPG de hasta 2 MB y 12 megapíxeles.");
    }

    record Archivo(String mime, byte[] bytes) {}
}
