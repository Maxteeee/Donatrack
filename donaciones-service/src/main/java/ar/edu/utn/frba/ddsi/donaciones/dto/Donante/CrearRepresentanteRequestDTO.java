package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CrearRepresentanteRequestDTO(
        @Valid @NotNull RepresentanteRegistroDTO representante) {}
