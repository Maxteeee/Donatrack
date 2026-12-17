package ar.edu.utn.frba.ddsi.logisticaservice.dto.response;

import java.util.List;

/**
 * Datos de una entrega ya confirmada, pensados para la landing pública: la galería y el mapa de
 * donaciones entregadas. El nombre de la entidad no viaja acá: el frontend lo resuelve por {@code
 * entidadId} contra el servicio de donaciones.
 */
public record EntregaEntregadaDTO(
        Long id,
        Long entidadId,
        String direccion,
        Double latitud,
        Double longitud,
        List<String> fotos,
        Integer cantidadDonaciones,
        List<Long> donacionIds) {}
