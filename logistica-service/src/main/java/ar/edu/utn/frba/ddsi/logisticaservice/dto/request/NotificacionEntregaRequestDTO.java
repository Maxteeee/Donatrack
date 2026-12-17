package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.TipoNotificacion;
import java.time.Instant;
import java.util.List;

public record NotificacionEntregaRequestDTO(
        List<Long> donacionIds,
        Long entidadId,
        TipoNotificacion tipo,
        String titulo,
        String mensaje,
        Instant fechaEmision) {}
