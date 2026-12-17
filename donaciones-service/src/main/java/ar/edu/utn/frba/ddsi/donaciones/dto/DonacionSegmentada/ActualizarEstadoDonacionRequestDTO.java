package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ActualizarEstadoDonacionRequestDTO(
        @NotNull TipoTransicionDonacion evento,
        @NotNull @NotBlank String motivo,
        Long necesidadId,
        Long entidadId) {}
