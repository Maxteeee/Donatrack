package ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response;

import java.util.List;

public record PlanningResultDTO(
        List<RouteResultDTO> routes, List<UnassignedDeliveryDTO> unassignedDeliveries) {}
