package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request;

import java.util.List;

public record PlanRouteRequestDTO(
        String requestId,
        TimeWindowDTO timeWindow,
        WareHouseDTO warehouse,
        List<DeliveryDTO> deliveries,
        List<TruckDTO> trucks) {}
