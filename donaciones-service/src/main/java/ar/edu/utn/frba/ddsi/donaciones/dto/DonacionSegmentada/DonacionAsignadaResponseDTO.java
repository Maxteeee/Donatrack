package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaAsignacionDTO;

public record DonacionAsignadaResponseDTO(
        Long id,
        Double cantidadTotalBienes,
        Double pesoTotalKg,
        Double volumenTotalM3,
        EntidadBeneficiariaAsignacionDTO entidadBeneficiaria) {}
