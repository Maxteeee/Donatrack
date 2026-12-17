package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

import java.util.List;

public record EntregaEntidadDTO(
        Long id, String estado, List<Long> donacionIds, List<String> fotos) {}
