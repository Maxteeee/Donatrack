package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

public record DonacionAsignadaDTO(
        Long id,
        Double cantidadTotalBienes,
        Double pesoTotalKg,
        Double volumenTotalM3,
        EntidadBeneficiariaDTO entidadBeneficiaria) {}
