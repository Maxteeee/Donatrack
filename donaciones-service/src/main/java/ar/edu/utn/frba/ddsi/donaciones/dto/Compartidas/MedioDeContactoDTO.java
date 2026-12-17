package ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record MedioDeContactoDTO(
        @NotNull @NotBlank String valor, @NotNull TipoMedio tipo, boolean esDefault) {}
