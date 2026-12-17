package ar.edu.utn.frba.ddsi.frontend.services;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.GetObjectResponse;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Único acceso al bucket privado. Las referencias públicas no dependen del endpoint de MinIO. */
@Service
public class AlmacenImagenes {
    public static final long MAXIMO_POR_FOTO = 8L * 1024 * 1024;
    private static final Logger log = LoggerFactory.getLogger(AlmacenImagenes.class);
    private static final Pattern NOMBRE =
            Pattern.compile(
                    "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.(jpg|png|webp)");
    private final MinioClient cliente;
    private final String bucket;

    public AlmacenImagenes(MinioClient cliente, @Value("${storage.minio.bucket}") String bucket) {
        this.cliente = cliente;
        this.bucket = bucket;
    }

    public List<MultipartFile> validar(List<MultipartFile> fotos, int maximo) {
        List<MultipartFile> recibidas =
                fotos == null
                        ? List.of()
                        : fotos.stream().filter(f -> f != null && !f.isEmpty()).toList();
        if (recibidas.size() > maximo) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podés subir hasta " + maximo + " fotos por envío.");
        }
        for (MultipartFile foto : recibidas) validar(foto);
        return recibidas;
    }

    public void validar(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) return;
        if (foto.getSize() > MAXIMO_POR_FOTO) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Cada foto puede pesar hasta 8 MB.");
        }
        extension(foto);
    }

    public List<String> guardar(String tipo, List<MultipartFile> fotos, int maximo) {
        validarTipo(tipo);
        List<MultipartFile> recibidas = validar(fotos, maximo);
        if (recibidas.isEmpty()) return List.of();
        List<String> referencias = new ArrayList<>();
        try {
            asegurarBucket();
            for (MultipartFile foto : recibidas) {
                String nombre = UUID.randomUUID() + extension(foto);
                String referencia = "/imagenes/" + tipo + "/" + nombre;
                // Incluye la escritura actual: un timeout puede ocurrir después de recibir el
                // objeto.
                referencias.add(referencia);
                try (InputStream contenido = foto.getInputStream()) {
                    cliente.putObject(
                            PutObjectArgs.builder()
                                    .bucket(bucket)
                                    .object(tipo + "/" + nombre)
                                    .stream(contenido, foto.getSize(), -1L)
                                    .contentType(tipoContenido(nombre))
                                    .build());
                }
            }
            return List.copyOf(referencias);
        } catch (Exception ex) {
            descartar(referencias);
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudieron guardar las fotos. Probá de nuevo en unos minutos.",
                    ex);
        }
    }

    private void asegurarBucket() throws Exception {
        if (cliente.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) return;
        try {
            cliente.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        } catch (ErrorResponseException ex) {
            if (!"BucketAlreadyOwnedByYou".equals(ex.errorResponse().code())) throw ex;
        }
    }

    public GetObjectResponse abrir(String tipo, String nombre) {
        validarTipo(tipo);
        if (!NOMBRE.matcher(nombre).matches()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        try {
            return cliente.getObject(
                    GetObjectArgs.builder().bucket(bucket).object(tipo + "/" + nombre).build());
        } catch (ErrorResponseException ex) {
            if (List.of("NoSuchKey", "NoSuchObject", "NoSuchBucket")
                    .contains(ex.errorResponse().code())) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            throw lecturaFallida(ex);
        } catch (Exception ex) {
            throw lecturaFallida(ex);
        }
    }

    private ResponseStatusException lecturaFallida(Exception ex) {
        return new ResponseStatusException(
                HttpStatus.SERVICE_UNAVAILABLE,
                "Las imágenes no están disponibles por el momento.",
                ex);
    }

    public void descartar(List<String> referencias) {
        for (String referencia : referencias) {
            if (!referencia.startsWith("/imagenes/")) continue;
            String objeto = referencia.substring("/imagenes/".length());
            String[] partes = objeto.split("/", -1);
            if (partes.length != 2
                    || !List.of("bienes", "entregas").contains(partes[0])
                    || !NOMBRE.matcher(partes[1]).matches()) continue;
            try {
                cliente.removeObject(
                        RemoveObjectArgs.builder().bucket(bucket).object(objeto).build());
            } catch (Exception ex) {
                log.warn("No se pudo descartar la imagen {}", referencia, ex);
            }
        }
    }

    public static String tipoContenido(String nombre) {
        if (nombre.endsWith(".jpg")) return "image/jpeg";
        if (nombre.endsWith(".png")) return "image/png";
        return "image/webp";
    }

    private void validarTipo(String tipo) {
        if (!List.of("bienes", "entregas").contains(tipo)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private String extension(MultipartFile foto) {
        byte[] cabecera;
        try (InputStream contenido = foto.getInputStream()) {
            cabecera = contenido.readNBytes(12);
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "No se pudo leer la foto seleccionada.", ex);
        }
        if (empiezaCon(cabecera, 0xFF, 0xD8, 0xFF)) return ".jpg";
        if (empiezaCon(cabecera, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)) return ".png";
        if (cabecera.length == 12
                && "RIFF".equals(new String(cabecera, 0, 4, StandardCharsets.US_ASCII))
                && "WEBP".equals(new String(cabecera, 8, 4, StandardCharsets.US_ASCII)))
            return ".webp";
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Solo se aceptan fotos en formato JPG, PNG o WEBP.");
    }

    private boolean empiezaCon(byte[] datos, int... firma) {
        if (datos.length < firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if ((datos[i] & 0xFF) != firma[i]) return false;
        }
        return true;
    }
}
