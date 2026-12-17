package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaEntidadDTO;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Cliente de integración contra Logística para las entregas que recibe una entidad beneficiaria.
 */
@Component
public class EntregasEntidadRestClient {
    private final RestClient logisticaClient;

    @Autowired
    public EntregasEntidadRestClient(
            @Qualifier("logisticaBackendRestClient") RestClient logisticaClient) {
        this.logisticaClient = logisticaClient;
    }

    EntregasEntidadRestClient(RestClient.Builder builder, String logisticaUrl) {
        this(builder.baseUrl(logisticaUrl).build());
    }

    /** Propaga {@link RestClientException}: quien llama decide si puede seguir sin Logística. */
    public List<EntregaEntidadDTO> obtenerEntregas(Long entidadId) {
        EntregaEntidadDTO[] respuesta =
                logisticaClient
                        .get()
                        .uri("/entidades/{entidadId}/entregas", entidadId)
                        .retrieve()
                        .body(EntregaEntidadDTO[].class);
        if (respuesta == null) throw new RestClientException("Respuesta vacía de Logística");
        return Arrays.asList(respuesta);
    }

    public void confirmarRecepcion(Long entregaId) {
        enviar(
                "/entregas/{id}/confirmar-recepcion",
                entregaId,
                null,
                "No se pudo confirmar la recepción");
    }

    public void reportarNoRecibida(Long entregaId, String motivo) {
        enviar(
                "/entregas/{id}/no-recibida",
                entregaId,
                motivo == null || motivo.isBlank() ? null : Map.of("motivo", motivo.trim()),
                "No se pudo informar la entrega como no recibida");
    }

    public void cargarFotos(Long entregaId, List<String> urls) {
        enviar(
                "/entregas/{id}/fotos",
                entregaId,
                urls,
                "No se pudieron guardar las fotos de la entrega");
    }

    private void enviar(String ruta, Long entregaId, Object cuerpo, String mensaje) {
        try {
            var pedido = logisticaClient.post().uri(ruta, entregaId);
            (cuerpo == null ? pedido : pedido.body(cuerpo)).retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            if (ex instanceof RestClientResponseException respuesta
                    && respuesta.getStatusCode().is4xxClientError()) {
                String detalle = null;
                try {
                    ErrorLogistica error = respuesta.getResponseBodyAs(ErrorLogistica.class);
                    detalle = error == null ? null : error.message();
                } catch (RuntimeException ignored) {
                    // El cuerpo no tenía el formato de error esperado: alcanza con el mensaje
                    // genérico.
                }
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        detalle == null || detalle.isBlank() ? mensaje : detalle,
                        ex);
            }
            // Logística u otro servicio no respondió: nada quedó registrado y se puede reintentar.
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, mensaje + ". Probá de nuevo en unos minutos.", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ErrorLogistica(String error, String message) {}
}
