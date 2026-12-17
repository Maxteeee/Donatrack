package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class SeguimientoRestClientTest {
    @Test
    void consultaContratosRealesConIdsDeSegmentosYFechasConOffset() {
        var donBuilder = RestClient.builder();
        var logBuilder = RestClient.builder();
        var donServer = MockRestServiceServer.bindTo(donBuilder).build();
        var logServer = MockRestServiceServer.bindTo(logBuilder).build();
        var client =
                new SeguimientoRestClient(
                        donBuilder, "http://donaciones", logBuilder, "http://logistica");
        donServer
                .expect(requestTo("http://donaciones/donantes/1/seguimiento"))
                .andRespond(
                        withSuccess(
                                """
            [{"id":10,"descripcion":"Jabón","entidadId":2,"entidadNombre":"Comedor"}]
            """,
                                MediaType.APPLICATION_JSON));
        donServer
                .expect(requestTo("http://donaciones/donantes/1/seguimiento/eventos?cursor=YWJj"))
                .andRespond(
                        withSuccess(
                                """
                {"eventos":[{"id":100,"donacionSegmentadaId":10,"tipo":"INICIO","fecha":"2026-10-10T01:00:00Z","motivo":"Inicio"}],"hayMas":false,"siguienteCursor":null}
                """,
                                MediaType.APPLICATION_JSON));
        logServer
                .expect(requestTo("http://logistica/seguimiento/entregas?donacionIds=10,11"))
                .andRespond(
                        withSuccess(
                                """
                {"entregas":[{"id":1,"donacionIds":[10],"entidadId":2,"direccion":"Calle","latitudDestino":-34.6,"longitudDestino":-58.4,"camionId":"truck-a","patente":"AA123BB","rutaId":"route-a","ubicacion":{"camionId":"truck-a","latitud":-34.61,"longitud":-58.41,"timestamp":"2026-10-10T01:00:00Z"}}],"avisos":[]}
                """,
                                MediaType.APPLICATION_JSON));

        assertEquals(10L, client.obtenerTraslados(1L).getFirst().id());
        assertEquals(
                "2026-10-10T01:00Z",
                client.obtenerEventos(1L, "YWJj").eventos().getFirst().fecha().toString());
        assertEquals(
                "truck-a",
                client.obtenerEntregas(List.of(10L, 11L)).entregas().getFirst().camionId());
        donServer.verify();
        logServer.verify();
    }

    @Test
    void respuestaVaciaYErrorNoSeConviertenEnListaSinActividad() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client =
                new SeguimientoRestClient(
                        builder, "http://donaciones", RestClient.builder(), "http://logistica");
        server.expect(requestTo("http://donaciones/donantes/1/seguimiento"))
                .andRespond(withNoContent());
        server.expect(requestTo("http://donaciones/donantes/2/seguimiento"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        assertThrows(RestClientException.class, () -> client.obtenerTraslados(1L));
        assertThrows(RestClientException.class, () -> client.obtenerTraslados(2L));
        server.verify();
    }
}
