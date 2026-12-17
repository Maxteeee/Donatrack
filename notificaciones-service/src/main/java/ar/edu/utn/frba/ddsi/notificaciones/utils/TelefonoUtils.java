package ar.edu.utn.frba.ddsi.notificaciones.utils;

public class TelefonoUtils {

    private static final String CODIGO_PAIS_ARGENTINA = "54";
    private static final String PREFIJO_CELULAR = "9";

    public static String normalizar(String telefono) {
        if (telefono == null || telefono.isBlank()) return telefono;

        String limpio = telefono.trim().replaceAll("[\\s\\-()\\.]", "");

        if (limpio.startsWith("+")) return limpio;

        if (limpio.startsWith("00")) return "+" + limpio.substring(2);

        String soloDigitos = limpio.replaceAll("\\D", "").replaceAll("^0+", "");
        if (soloDigitos.isEmpty()) return telefono;

        if (soloDigitos.startsWith(CODIGO_PAIS_ARGENTINA) && soloDigitos.length() > 10) {
            return "+" + soloDigitos;
        }

        return "+" + CODIGO_PAIS_ARGENTINA + PREFIJO_CELULAR + soloDigitos;
    }
}
