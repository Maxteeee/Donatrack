package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import jakarta.validation.constraints.NotNull;

public record ActualizarDestacadaRequestDTO(@NotNull Boolean esDestacada) {}
