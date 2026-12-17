package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record CrearEntidadBeneficiariaRequestDTO(
        @NotNull @NotBlank String razonSocial,
        @Valid @NotNull DireccionDTO direccion,
        @Valid @NotNull MedioDeContactoDTO telefono,
        @Valid @NotNull List<RepresentanteRegistroDTO> representantes,
        @NotNull TipoEntidadBeneficiaria tipo) {}
