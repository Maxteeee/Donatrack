package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoDestinatario;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoNotificacion;
import java.time.Instant;
import java.util.UUID;

public record NotificacionDTO(
        TipoDestinatario destinatarioTipo,
        Long destinatarioId,
        TipoNotificacion tipo,
        String titulo,
        String mensaje,
        Instant fechaEmision,
        UUID eventId) {
    public NotificacionDTO(
            TipoDestinatario destinatarioTipo,
            Long destinatarioId,
            TipoNotificacion tipo,
            String titulo,
            String mensaje,
            Instant fechaEmision) {
        this(destinatarioTipo, destinatarioId, tipo, titulo, mensaje, fechaEmision, null);
    }
}
