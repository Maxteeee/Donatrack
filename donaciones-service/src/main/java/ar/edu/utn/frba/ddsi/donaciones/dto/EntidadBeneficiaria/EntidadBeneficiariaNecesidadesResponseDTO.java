package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import java.util.List;

public record EntidadBeneficiariaNecesidadesResponseDTO(
        Long id,
        String razonSocial,
        long donacionesTotales,
        List<NecesidadActivaResponseDTO> necesidadesActivas) {}
