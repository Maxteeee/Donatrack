package ar.edu.utn.frba.ddsi.common.security;

import java.time.Instant;

public record ErrorResponse(String error, String message, Instant timestamp) {}
