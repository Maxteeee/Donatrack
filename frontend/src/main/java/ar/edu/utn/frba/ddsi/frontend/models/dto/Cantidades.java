package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** Formato de cantidades y unidades de medida para las vistas. */
public final class Cantidades {
    private static final DecimalFormatSymbols SIMBOLOS =
            DecimalFormatSymbols.getInstance(Locale.of("es", "AR"));

    private Cantidades() {}

    public static String formatear(double cantidad) {
        return new DecimalFormat("#,##0.##", SIMBOLOS).format(cantidad);
    }

    public static String unidad(String unidadBackend) {
        if (unidadBackend == null) return "";
        return switch (unidadBackend) {
            case "KILOGRAMOS" -> "kg";
            case "GRAMOS" -> "g";
            case "LITROS" -> "l";
            case "UNIDADES" -> "unidades";
            default -> unidadBackend.toLowerCase(Locale.ROOT);
        };
    }
}
