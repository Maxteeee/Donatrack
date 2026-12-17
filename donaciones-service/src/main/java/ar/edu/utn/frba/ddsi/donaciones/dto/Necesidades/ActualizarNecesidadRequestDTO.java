package ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record ActualizarNecesidadRequestDTO(
        @NotBlank String descripcion,
        @Valid PeriodoNecesidadRequestDTO periodo,
        @Positive Double cantidadSolicitada) {}
