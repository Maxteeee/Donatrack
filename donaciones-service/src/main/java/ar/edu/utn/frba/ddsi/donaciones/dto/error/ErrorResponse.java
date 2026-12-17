package ar.edu.utn.frba.ddsi.donaciones.dto.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp,
        @JsonInclude(JsonInclude.Include.NON_EMPTY) Map<String, String> fieldErrors) {
    public ErrorResponse(String error, String message, Instant timestamp) {
        this(error, message, timestamp, Map.of());
    }
}
