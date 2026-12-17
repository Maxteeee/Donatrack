package ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CrearNecesidadRequestDTO(
        @NotNull Long entidadBeneficiariaId,
        @NotNull TipoNecesidad tipo,
        @Valid // si no es null, valida
                PeriodoNecesidadRequestDTO periodoNecesidad,
        @NotBlank String descripcion,
        @NotNull Long subcategoriaId,
        @Positive @NotNull Double cantidadSolicitada) {}
