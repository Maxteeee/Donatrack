package ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DireccionDTO(
        @NotNull @NotBlank String calle,
        @NotNull @NotBlank String altura,
        @NotNull @NotBlank String ciudad,
        @NotNull @NotBlank String provincia,
        Double latitud,
        Double longitud) {}
