package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;

public final class RutaMapper {

    private RutaMapper() {}

    public static Ruta construirRutaBase(RouteResultDTO route) {

        String id = route.assignedRouteId();
        LocalDateTime inicio = parseFecha(route.estimatedStartTime());
        LocalDateTime fin = parseFecha(route.estimatedEndTime());

        Ruta ruta = new Ruta(id, inicio, fin, route.totalDistanceKm(), route.totalDurationMins());

        return ruta;
    }

    private static LocalDateTime parseFecha(String isoDateTime) {
        if (isoDateTime == null) return null;
        return OffsetDateTime.parse(isoDateTime).toLocalDateTime();
    }
}
