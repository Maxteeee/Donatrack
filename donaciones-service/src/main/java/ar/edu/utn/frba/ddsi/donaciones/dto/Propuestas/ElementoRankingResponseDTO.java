package ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas;

import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaResumenResponseDTO;

public record ElementoRankingResponseDTO(
        int posicion,
        double puntaje,
        EntidadBeneficiariaResumenResponseDTO entidad,
        Long necesidadId) {}
