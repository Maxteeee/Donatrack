package ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import java.util.List;

public record PropuestasResponseDTO(
        Long id,
        Long donacionSegmentadaId,
        EstadoPropuesta estado,
        List<CoincidenciaResponseDTO> coincidenciasIds,
        List<RankingResponseDTO> rankings) {}
