package ar.edu.utn.frba.ddsi.donaciones.dto.Notificaciones;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;

public record NotificacionEntregaRequestDTO(
        @NotEmpty List<@NotNull @Positive Long> donacionIds,
        @NotNull @Positive Long entidadId,
        @NotNull TipoNotificacion tipo,
        @NotBlank @Size(max = 255) String titulo,
        @NotBlank String mensaje,
        @NotNull Instant fechaEmision) {}
