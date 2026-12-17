package ar.edu.utn.frba.ddsi.common.importaciones;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.function.Function;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Contrato interno de importaciones. Cada elemento confirma su propia transacción. */
public final class Lotes {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(Lotes.class);

    private Lotes() {}

    public interface ConClave {
        String clave();
    }

    public record Cuenta(String clave, String email, String contrasena, String rol)
            implements ConClave {}

    public record Contacto(String clave, Long donanteId, String nombre, String email)
            implements ConClave {}

    public record Perfil(String clave, Long donanteId, String nombre) implements ConClave {}

    public record Activacion(String clave, Long usuarioAuthId) implements ConClave {}

    public record Resultado(String clave, boolean exito, String codigo, Long usuarioAuthId) {
        public static Resultado ok(String clave, Long id) {
            return new Resultado(clave, true, null, id);
        }

        public static Resultado error(String clave, String codigo) {
            return new Resultado(clave, false, codigo, null);
        }
    }

    public static <T extends ConClave> List<Resultado> procesar(
            List<T> elementos, Function<T, Resultado> accion) {
        validar(elementos);
        return elementos.stream()
                .map(
                        item -> {
                            try {
                                return accion.apply(item);
                            } catch (IllegalArgumentException e) {
                                return Resultado.error(item.clave(), "VALIDACION_O_CONFLICTO");
                            } catch (RuntimeException e) {
                                log.debug(
                                        "Error transitorio al procesar la clave de importación {}",
                                        item.clave(),
                                        e);
                                return Resultado.error(item.clave(), "ERROR_TEMPORAL");
                            }
                        })
                .toList();
    }

    /** Permite validar el sobre antes de realizar consultas compartidas por todo el lote. */
    public static void validar(List<? extends ConClave> elementos) {
        if (elementos == null || elementos.isEmpty() || elementos.size() > 250)
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "El lote debe tener entre 1 y 250 registros");
        Set<String> claves = new HashSet<>();
        for (ConClave item : elementos) {
            if (item == null
                    || item.clave() == null
                    || item.clave().isBlank()
                    || item.clave().length() > 100
                    || !claves.add(item.clave()))
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Las claves del lote deben ser únicas y válidas");
        }
    }

    public static void requerir(boolean condicion) {
        if (!condicion)
            throw new IllegalArgumentException(
                    "Datos inválidos o incompatibles con la clave de origen");
    }

    public static String huella(Object... valores) {
        StringBuilder texto = new StringBuilder();
        for (Object valor : valores) {
            String s = String.valueOf(valor);
            texto.append(s.length()).append(':').append(s);
        }
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(texto.toString().getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
