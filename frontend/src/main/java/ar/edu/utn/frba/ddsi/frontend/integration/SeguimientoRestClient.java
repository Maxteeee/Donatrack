package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.*;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class SeguimientoRestClient {
    private final RestClient donaciones;
    private final RestClient logistica;

    @Autowired
    public SeguimientoRestClient(
            @Qualifier("donacionesBackendRestClient") RestClient donaciones,
            @Qualifier("logisticaBackendRestClient") RestClient logistica) {
        this.donaciones = donaciones;
        this.logistica = logistica;
    }

    SeguimientoRestClient(
            RestClient.Builder donacionesBuilder,
            String donacionesUrl,
            RestClient.Builder logisticaBuilder,
            String logisticaUrl) {
        this.donaciones = donacionesBuilder.baseUrl(donacionesUrl).build();
        this.logistica = logisticaBuilder.baseUrl(logisticaUrl).build();
    }

    public List<Segmento> obtenerTraslados(Long donanteId) {
        var body =
                donaciones
                        .get()
                        .uri("/donantes/{id}/seguimiento", donanteId)
                        .retrieve()
                        .body(Segmento[].class);
        if (body == null)
            throw new RestClientException("Respuesta vacía de seguimiento de Donaciones");
        return Arrays.asList(body);
    }

    public PaginaEventos obtenerEventos(Long donanteId, String cursor) {
        var body =
                donaciones
                        .get()
                        .uri(
                                builder -> {
                                    builder.path("/donantes/{id}/seguimiento/eventos");
                                    if (cursor != null && !cursor.isBlank())
                                        builder.queryParam("cursor", cursor);
                                    return builder.build(donanteId);
                                })
                        .retrieve()
                        .body(PaginaEventos.class);
        if (body == null) throw new RestClientException("Respuesta vacía del historial");
        return body;
    }

    public Logistica obtenerEntregas(List<Long> ids) {
        var body =
                logistica
                        .get()
                        .uri(
                                builder ->
                                        builder.path("/seguimiento/entregas")
                                                .queryParam(
                                                        "donacionIds",
                                                        ids.stream()
                                                                .map(String::valueOf)
                                                                .collect(Collectors.joining(",")))
                                                .build())
                        .retrieve()
                        .body(Logistica.class);
        if (body == null) throw new RestClientException("Respuesta vacía de Logística");
        return body;
    }
}
