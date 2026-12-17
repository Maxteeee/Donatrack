package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import lombok.Builder;

@Builder
public record MetricasAcumuladasResponseDTO(
        int totalDonaciones,
        int totalDonacionesExitosas,
        double totalBienesDonados,
        int cantidadOrganizacionesAyudadas) {}
