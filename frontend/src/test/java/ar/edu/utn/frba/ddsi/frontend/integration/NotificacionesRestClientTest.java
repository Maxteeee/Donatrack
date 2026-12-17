package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class NotificacionesRestClientTest {
    private MockRestServiceServer server;
    private NotificacionesRestClient client;
    private static final String URL =
            "http://localhost:8081/notificaciones?destinatarioTipo=DONANTE&destinatarioId=501";

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new NotificacionesRestClient(builder, "http://localhost:8081");
    }

    @Test
    void consultaDonanteYMapeaMensajeFechaArgentinaYEstadoSinAlterarOrden() {
        server.expect(requestTo(URL))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                [{"id":20,"tipo":"EN_CAMINO","titulo":"En camino","mensaje":"Texto del productor",
                  "fechaEmision":"2026-10-10T01:30:00Z","leida":false},
                 {"id":19,"tipo":"MISION_CUMPLIDA","titulo":"Logro","mensaje":"Misión completada",
                  "fechaEmision":"2026-10-09T16:00:00Z","leida":true}]
                """,
                                MediaType.APPLICATION_JSON));

        var avisos = client.obtenerNotificacionesPorDonante(501L);

        assertEquals(2, avisos.size());
        assertEquals(20L, avisos.getFirst().getId());
        assertEquals("En camino", avisos.getFirst().getTitulo());
        assertEquals("Texto del productor", avisos.getFirst().getTexto());
        assertEquals("09/10/2026 22:30", avisos.getFirst().getFecha());
        assertEquals("EN_CAMINO", avisos.getFirst().getTipo());
        assertFalse(avisos.getFirst().isLeida());
        assertEquals(19L, avisos.getLast().getId());
        assertTrue(avisos.getLast().isLeida());
        server.verify();
    }

    @Test
    void listaVaciaNoAgregaAvisosSimulados() {
        server.expect(requestTo(URL)).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        assertTrue(client.obtenerNotificacionesPorDonante(501L).isEmpty());
        server.verify();
    }

    @Test
    void falloBackendSePropagaSinMock() {
        server.expect(requestTo(URL)).andRespond(withServerError());
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.obtenerNotificacionesPorDonante(501L));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void marcadoHacePatchDirectoANotificacionesParaElDonante() {
        server.expect(
                        requestTo(
                                "http://localhost:8081/notificaciones/leidas?destinatarioTipo=DONANTE&destinatarioId=501"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withNoContent());

        client.marcarTodasComoLeidasPorDonante(501L);

        server.verify();
    }

    @Test
    void falloDeMarcadoSePropagaSinSimularExito() {
        server.expect(
                        requestTo(
                                "http://localhost:8081/notificaciones/leidas?destinatarioTipo=DONANTE&destinatarioId=501"))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withServerError());

        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.marcarTodasComoLeidasPorDonante(501L));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void cuerpoAusenteNoSeConfundeConBandejaVacia() {
        server.expect(requestTo(URL)).andRespond(withNoContent());
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.obtenerNotificacionesPorDonante(501L));
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }
}
