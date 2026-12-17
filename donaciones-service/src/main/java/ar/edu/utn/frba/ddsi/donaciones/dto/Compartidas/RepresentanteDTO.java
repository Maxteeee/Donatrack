package ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RepresentanteDTO(
        Long id,
        @Valid MedioDeContactoDTO medioPreferido,
        @NotNull @Valid List<MedioDeContactoDTO> mediosDeContacto) {}
