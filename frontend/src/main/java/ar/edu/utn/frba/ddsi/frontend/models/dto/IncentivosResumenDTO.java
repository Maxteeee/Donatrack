package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

public record IncentivosResumenDTO(
        String categoria,
        int insigniasGanadas,
        int insigniasTotales,
        List<MisionProgresoDTO> misiones,
        List<InsigniaProgresoDTO> insignias) {
    public IncentivosResumenDTO(
            int insigniasGanadas,
            int insigniasTotales,
            List<MisionProgresoDTO> misiones,
            List<InsigniaProgresoDTO> insignias) {
        this(null, insigniasGanadas, insigniasTotales, misiones, insignias);
    }
}
