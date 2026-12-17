package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record ActualizarEstadosDonacionesEnMasaRequestDTO(
        @NotNull List<Long> donacionIds,
        @NotNull String evento,
        @NotNull @NotBlank String motivo,
        Long necesidadId,
        Long entidadId) {}
