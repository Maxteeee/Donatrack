package ar.edu.utn.frba.ddsi.logisticaservice.config;

import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.RoutingPort;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificadorInicioWebhook implements ApplicationRunner {
    private final RoutingPort routingPort;
    private final RoutingProperties routingProperties;

    @Override
    public void run(ApplicationArguments args) {
        String urlActual = routingProperties.callbackUrl();
        routingPort.actualizarCallbackUrl(urlActual);
    }
}
