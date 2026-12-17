package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import java.time.Instant;

public record CamionPosicionDTO(Double latitud, Double longitud, Instant timestamp) {}
