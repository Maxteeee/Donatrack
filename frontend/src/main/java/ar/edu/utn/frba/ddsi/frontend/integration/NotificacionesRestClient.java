package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.NotificacionDTO;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class NotificacionesRestClient {
    private static final DateTimeFormatter FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(ZoneId.of("America/Argentina/Buenos_Aires"));

    private static final String DONANTE = "DONANTE";
    private static final String ENTIDAD_BENEFICIARIA = "ENTIDAD_BENEFICIARIA";

    private final RestClient notificacionesClient;

    @Autowired
    public NotificacionesRestClient(
            @Qualifier("notificacionesBackendRestClient") RestClient notificacionesClient) {
        this.notificacionesClient = notificacionesClient;
    }

    NotificacionesRestClient(RestClient.Builder builder, String notificacionesUrl) {
        this(builder.baseUrl(notificacionesUrl).build());
    }

    public List<NotificacionDTO> obtenerNotificacionesPorDonante(Long donanteId) {
        return obtenerNotificaciones(DONANTE, donanteId);
    }

    public void marcarTodasComoLeidasPorDonante(Long donanteId) {
        marcarTodasComoLeidas(DONANTE, donanteId);
    }

    public List<NotificacionDTO> obtenerNotificacionesPorEntidad(Long entidadId) {
        return obtenerNotificaciones(ENTIDAD_BENEFICIARIA, entidadId);
    }

    public void marcarTodasComoLeidasPorEntidad(Long entidadId) {
        marcarTodasComoLeidas(ENTIDAD_BENEFICIARIA, entidadId);
    }

    private List<NotificacionDTO> obtenerNotificaciones(
            String destinatarioTipo, Long destinatarioId) {
        try {
            NotificacionResponse[] respuesta =
                    notificacionesClient
                            .get()
                            .uri(
                                    uri ->
                                            uri.path("/notificaciones")
                                                    .queryParam(
                                                            "destinatarioTipo", destinatarioTipo)
                                                    .queryParam("destinatarioId", destinatarioId)
                                                    .build())
                            .retrieve()
                            .body(NotificacionResponse[].class);
            if (respuesta == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "Respuesta vacía del servicio de notificaciones");
            }
            return Arrays.stream(respuesta)
                    .map(
                            n ->
                                    new NotificacionDTO(
                                            n.id(),
                                            n.titulo(),
                                            n.mensaje(),
                                            FECHA.format(n.fechaEmision()),
                                            n.leida(),
                                            n.tipo()))
                    .toList();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "No se pudieron consultar las notificaciones", ex);
        }
    }

    private void marcarTodasComoLeidas(String destinatarioTipo, Long destinatarioId) {
        try {
            notificacionesClient
                    .patch()
                    .uri(
                            uri ->
                                    uri.path("/notificaciones/leidas")
                                            .queryParam("destinatarioTipo", destinatarioTipo)
                                            .queryParam("destinatarioId", destinatarioId)
                                            .build())
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "No se pudieron marcar las notificaciones como leídas",
                    ex);
        }
    }

    private record NotificacionResponse(
            Long id,
            String tipo,
            String titulo,
            String mensaje,
            Instant fechaEmision,
            boolean leida) {}
}
