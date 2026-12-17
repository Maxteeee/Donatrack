package ar.edu.utn.frba.ddsi.logisticaservice.clients;

import ar.edu.utn.frba.ddsi.logisticaservice.config.RoutingProperties;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.request.PlanRouteRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.PlanRouteResponseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.RoutingPort;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class RoutingRestAdapter implements RoutingPort {

    private final RestClient restClient;
    private final RoutingProperties routingProperties;

    @Override
    public PlanRouteResponseDTO planificar(PlanRouteRequestDTO request) {

        try {
            log.debug("Enviando lote al componente externo");
            return restClient
                    .post()
                    .uri(routingProperties.baseUrl() + "/plan-route")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + routingProperties.apiKey())
                    .body(request)
                    .retrieve()
                    .body(PlanRouteResponseDTO.class);

        } catch (Exception e) {
            throw new RuntimeException("Error al comunicarse con el servicio de planificación", e);
        }
    }

    @Override
    public void actualizarCallbackUrl(String nuevaUrl) {

        if (nuevaUrl == null || nuevaUrl.isBlank()) {
            log.warn(
                    "La URL de callback está vacía en las properties. Se omite la actualización en el proveedor.");
            return;
        }

        if (routingProperties.baseUrl() == null || routingProperties.apiKey() == null) {
            log.error("Faltan las credenciales (baseUrl o apiKey) en el application.properties");
            return;
        }

        try {
            log.debug("Actualizando webhook del proveedor externo");

            restClient
                    .patch()
                    .uri(routingProperties.baseUrl() + "/groups/me")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + routingProperties.apiKey())
                    .body(Map.of("callbackUrl", nuevaUrl))
                    .retrieve()
                    .toBodilessEntity();

            log.debug("Webhook actualizado en el proveedor externo");

        } catch (Exception e) {
            log.warn(
                    "No se pudo actualizar el webhook; la aplicación continúa con la configuración anterior",
                    e);
        }
    }
}
