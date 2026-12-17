package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

import java.util.List;

public record SeguimientoResponseDTO(List<EntregaSeguimientoDTO> entregas, List<String> avisos) {}
