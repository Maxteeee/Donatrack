package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ActualizarDescripcionDonacionRequestDTO(@NotNull @NotBlank String descripcion) {}
