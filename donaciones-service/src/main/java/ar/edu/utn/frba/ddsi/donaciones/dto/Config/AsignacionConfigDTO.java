package ar.edu.utn.frba.ddsi.donaciones.dto.Config;

public record AsignacionConfigDTO(
        double pesoTextual,
        double pesoVolumen,
        double pesoTipo,
        double factorSuavizado,
        int maxEntidades,
        double puntajeExtraordinaria,
        double puntajeRecurrente) {}
