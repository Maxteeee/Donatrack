package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

public record DonacionDepositoDTO(
        Long id,
        String donante,
        String articulo,
        Double cantidad,
        LocalDate vencimiento,
        String estado,
        Long entidadAsignadaId,
        String entidadAsignada,
        List<CandidatoAsignacionDTO> candidatos,
        Map<String, List<CandidatoAsignacionDTO>> rankings,
        boolean esDestacada,
        LocalDate fecha) {
    public String motivoNoDestacable() {
        if (!"Entregada".equals(estado)) return "Solo entregadas";
        if (entidadAsignadaId == null) return "Sin entidad asignada";
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        if (fecha == null || fecha.isBefore(hoy.minusDays(29)) || fecha.isAfter(hoy))
            return "Fuera de los últimos 30 días";
        return null;
    }
}
