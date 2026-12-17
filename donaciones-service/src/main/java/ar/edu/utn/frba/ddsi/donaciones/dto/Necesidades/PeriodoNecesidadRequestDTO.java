package ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoPeriodo;
import jakarta.validation.constraints.NotNull;

public record PeriodoNecesidadRequestDTO(@NotNull TipoPeriodo tipo, Integer cantidad) {}
