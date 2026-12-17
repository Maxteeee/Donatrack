package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CrearMedioContactoRequestDTO(
        @NotNull @Valid MedioDeContactoDTO nuevoMedio, boolean setAsDefault) {}
