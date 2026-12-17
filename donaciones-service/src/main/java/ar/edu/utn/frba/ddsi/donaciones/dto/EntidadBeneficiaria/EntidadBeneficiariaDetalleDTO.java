package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.RepresentanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import java.util.List;

public record EntidadBeneficiariaDetalleDTO(
        Long id,
        String razonSocial,
        DireccionDTO direccion,
        MedioDeContactoDTO telefono,
        List<RepresentanteResponseDTO> representantes,
        TipoEntidadBeneficiaria tipo,
        List<NecesidadResumenDTO> necesidades) {}
