package ar.edu.utn.frba.ddsi.logisticaservice.services.ports;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.PlanRouteRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.PlanRouteResponseDTO;

public interface RoutingPort {
    PlanRouteResponseDTO planificar(PlanRouteRequestDTO request);

    void actualizarCallbackUrl(String nuevaUrl);
}
