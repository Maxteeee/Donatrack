package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

import java.time.Instant;

public record UbicacionDTO(String camionId, Double latitud, Double longitud, Instant timestamp) {}
