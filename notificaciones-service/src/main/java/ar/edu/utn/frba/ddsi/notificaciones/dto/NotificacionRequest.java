package ar.edu.utn.frba.ddsi.notificaciones.dto;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoNotificacion;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.UUID;

public record NotificacionRequest(
        @NotNull TipoDestinatario destinatarioTipo,
        @NotNull @Positive Long destinatarioId,
        @NotNull TipoNotificacion tipo,
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank String mensaje,
        @NotNull Instant fechaEmision,
        UUID eventId) {
    public NotificacionRequest(
            TipoDestinatario destinatarioTipo,
            Long destinatarioId,
            TipoNotificacion tipo,
            String titulo,
            String mensaje,
            Instant fechaEmision) {
        this(destinatarioTipo, destinatarioId, tipo, titulo, mensaje, fechaEmision, null);
    }
}
