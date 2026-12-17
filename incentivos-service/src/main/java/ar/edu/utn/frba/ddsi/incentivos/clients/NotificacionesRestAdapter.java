package ar.edu.utn.frba.ddsi.incentivos.clients;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.NotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoDestinatario;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class NotificacionesRestAdapter implements NotificacionesPort {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesRestAdapter.class);

    private final RestTemplate restTemplate;

    public NotificacionesRestAdapter(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Value("${notificaciones.base-url}")
    private String baseUrl;

    @Value("${app.auth.internal-token}")
    private String internalToken;

    @Override
    public void enviarNotificacion(Perfil perfil, ContenidoNotificacionDTO contenido) {
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        TipoDestinatario.DONANTE,
                        perfil.getDonanteId(),
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision());
        enviar(notificacion);
    }

    private void enviar(NotificacionDTO notificacion) {
        restTemplate.exchange(
                baseUrl + "/notificaciones",
                HttpMethod.POST,
                new HttpEntity<>(notificacion, headers()),
                String.class);
        log.debug("Notificacion enviada al destinatario ID: {}", notificacion.destinatarioId());
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(InternalTokenOrAdminAuthorizationManager.HEADER, internalToken);
        return headers;
    }
}
