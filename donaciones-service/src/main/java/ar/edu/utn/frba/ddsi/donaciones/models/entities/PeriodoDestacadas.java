package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import java.time.LocalDate;
import java.time.ZoneId;

public final class PeriodoDestacadas {
    private PeriodoDestacadas() {}

    public static LocalDate hoy() {
        return LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
    }

    public static boolean incluye(LocalDate fecha, LocalDate hoy) {
        return fecha != null && !fecha.isBefore(hoy.minusDays(29)) && !fecha.isAfter(hoy);
    }
}
