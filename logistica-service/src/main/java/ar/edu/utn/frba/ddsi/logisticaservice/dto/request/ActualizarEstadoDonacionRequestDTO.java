package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

public record ActualizarEstadoDonacionRequestDTO(
        String evento, String motivo, Long necesidadId, Long entidadId) {}
