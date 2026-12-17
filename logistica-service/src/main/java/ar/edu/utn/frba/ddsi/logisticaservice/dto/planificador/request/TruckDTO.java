package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request;

public record TruckDTO(
        String truckId, // Se mantiene String para compatibilidad con Camion.id y servicio externo
        // de routing
        Double weightCapacityKg,
        Double volumeCapacityM3) {}
