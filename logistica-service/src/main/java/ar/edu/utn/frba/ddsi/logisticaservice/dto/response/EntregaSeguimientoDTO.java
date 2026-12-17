package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

import java.util.List;

public record EntregaSeguimientoDTO(
        Long id,
        List<Long> donacionIds,
        Long entidadId,
        String direccion,
        Double latitudDestino,
        Double longitudDestino,
        String camionId,
        String patente,
        String rutaId,
        UbicacionDTO ubicacion) {}
