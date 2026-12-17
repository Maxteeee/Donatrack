package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import java.util.List;

public record ActualizarEstadosDonacionesBulkRequestDTO(
        List<Long> donacionIds, String evento, String motivo, Long necesidadId, Long entidadId) {}
