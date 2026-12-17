package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response;

import java.util.List;

public record RouteResultDTO(
        String truckId, // Se mantiene String para compatibilidad con Camion.id y servicio externo
        String assignedRouteId, // ID externo del proveedor, se mantiene String
        String estimatedStartTime,
        String estimatedEndTime,
        Double totalDistanceKm,
        Integer totalDurationMins,
        List<StopDTO> stops) {}
