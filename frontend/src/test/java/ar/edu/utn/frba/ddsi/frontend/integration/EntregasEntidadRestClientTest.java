package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

class EntregasEntidadRestClientTest {
    private static final String BASE = "http://localhost:8083";
    private MockRestServiceServer server;
    private EntregasEntidadRestClient client;

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new EntregasEntidadRestClient(builder, BASE);
    }

    @Test
    void consultaLasEntregasDeLaEntidadConEstadoDonacionesYFotos() {
        server.expect(requestTo(BASE + "/entidades/3/entregas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":1,"estado":"EN_TRASLADO","donacionIds":[20,21],"fotos":[]},
                         {"id":2,"estado":"ENTREGADA","donacionIds":[19],"fotos":["/uploads/entregas/a.jpg"]}]
                        """,
                                MediaType.APPLICATION_JSON));

        var entregas = client.obtenerEntregas(3L);

        assertEquals(2, entregas.size());
        assertEquals("EN_TRASLADO", entregas.getFirst().estado());
        assertEquals(List.of(20L, 21L), entregas.getFirst().donacionIds());
        assertEquals(List.of("/uploads/entregas/a.jpg"), entregas.getLast().fotos());
        server.verify();
    }

    @Test
    void falloAlConsultarSePropagaParaQueElLlamadorDecidaComoSeguir() {
        server.expect(requestTo(BASE + "/entidades/3/entregas")).andRespond(withServerError());
        assertThrows(RestClientException.class, () -> client.obtenerEntregas(3L));
        server.verify();
    }

    @Test
    void accionesHacenPostSobreLaEntregaYLasFotosViajanComoListaDeUrls() {
        server.expect(requestTo(BASE + "/entregas/1/confirmar-recepcion"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());
        server.expect(requestTo(BASE + "/entregas/1/no-recibida"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withNoContent());
        server.expect(requestTo(BASE + "/entregas/1/fotos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        content()
                                .json(
                                        """
                        ["/uploads/entregas/a.jpg","/uploads/entregas/b.png"]
                        """))
                .andRespond(withSuccess());

        client.confirmarRecepcion(1L);
        client.reportarNoRecibida(1L, null);
        client.cargarFotos(1L, List.of("/uploads/entregas/a.jpg", "/uploads/entregas/b.png"));

        server.verify();
    }

    @Test
    void reglaDeNegocioConservaElMensajeDeLogisticaYCaidaUsaElGenerico() {
        server.expect(requestTo(BASE + "/entregas/1/confirmar-recepcion"))
                .andRespond(
                        withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        """
                        {"error":"business_rule_violation","message":"La entrega debe estar EN_TRASLADO para poder entregarse"}
                        """));
        server.expect(requestTo(BASE + "/entregas/1/confirmar-recepcion"))
                .andRespond(withServerError());

        var regla =
                assertThrows(ResponseStatusException.class, () -> client.confirmarRecepcion(1L));
        assertEquals(HttpStatus.BAD_REQUEST, regla.getStatusCode());
        assertEquals("La entrega debe estar EN_TRASLADO para poder entregarse", regla.getReason());

        var caida =
                assertThrows(ResponseStatusException.class, () -> client.confirmarRecepcion(1L));
        assertEquals(HttpStatus.BAD_GATEWAY, caida.getStatusCode());
        assertEquals(
                "No se pudo confirmar la recepción. Probá de nuevo en unos minutos.",
                caida.getReason());
        server.verify();
    }
}
