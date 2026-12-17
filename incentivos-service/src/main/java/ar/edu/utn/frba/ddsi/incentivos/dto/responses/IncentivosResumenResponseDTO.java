package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import java.util.List;

public record IncentivosResumenResponseDTO(
        String categoria,
        int insigniasGanadas,
        int insigniasTotales,
        List<MisionProgresoResponseDTO> misiones,
        List<InsigniaProgresoResponseDTO> insignias) {
    public IncentivosResumenResponseDTO(
            int insigniasGanadas,
            int insigniasTotales,
            List<MisionProgresoResponseDTO> misiones,
            List<InsigniaProgresoResponseDTO> insignias) {
        this(null, insigniasGanadas, insigniasTotales, misiones, insignias);
    }
}
