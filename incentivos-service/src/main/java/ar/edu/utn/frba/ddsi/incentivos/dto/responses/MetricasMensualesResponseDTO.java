package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import java.time.YearMonth;
import lombok.Builder;

@Builder
public record MetricasMensualesResponseDTO(
        YearMonth periodo,
        int cantidadDonaciones,
        int cantidadDonacionesExitosas,
        double totalBienes,
        int cantidadOrganizacionesAyudadas,
        int cantidadMisionesCompletadas) {}
