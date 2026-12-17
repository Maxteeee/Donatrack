package ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record RepresentanteRegistroDTO(
        Long usuarioAuthId, @NotNull @Valid List<MedioDeContactoDTO> mediosDeContacto) {}
