package ar.edu.utn.frba.ddsi.incentivos.clients;

import ar.edu.utn.frba.ddsi.incentivos.dto.HitoNotificacionDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Component
public class N8nWebhookClient {

    private final RestTemplate restTemplate;
    private final String webhookUrl;

    public N8nWebhookClient(
            @Value("${N8N_WEBHOOK_URL:http://localhost:5678/webhook-test/nueva-insignia}")
                    String webhookUrl) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(2_000);
        requestFactory.setReadTimeout(10_000);
        this.restTemplate = new RestTemplate(requestFactory);
        this.webhookUrl = webhookUrl;
    }

    public void enviarNotificacion(HitoNotificacionDTO payload) {
        enviarNotificacionYObtenerResultado(payload);
    }

    public boolean enviarNotificacionYObtenerResultado(HitoNotificacionDTO payload) {
        try {
            ResponseEntity<String> respuesta =
                    restTemplate.postForEntity(webhookUrl, payload, String.class);
            log.debug("Hito aceptado a n8n con éxito. Estado: {}", respuesta.getStatusCode());
            return respuesta.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.error("No se pudo difundir el hito en n8n", e);
            return false;
        }
    }
}
