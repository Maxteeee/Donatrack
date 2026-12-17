package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record EliminarRepresentanteRequestDTO(@NotNull @Valid RepresentanteDTO representante) {}
