package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;

public record ActualizarEntidadBeneficiariaRequestDTO(
        String razonSocial,
        DireccionDTO direccion,
        MedioDeContactoDTO telefono,
        TipoEntidadBeneficiaria tipo) {}
