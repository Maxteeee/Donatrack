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

class NotificacionesEntidadRestClientTest {
    private static final String CONSULTA =
            "http://localhost:8081/notificaciones?destinatarioTipo=ENTIDAD_BENEFICIARIA&destinatarioId=3";
    private static final String MARCADO =
            "http://localhost:8081/notificaciones/leidas?destinatarioTipo=ENTIDAD_BENEFICIARIA&destinatarioId=3";
    private MockRestServiceServer server;
    private NotificacionesRestClient client;

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new NotificacionesRestClient(builder, "http://localhost:8081");
    }

    @Test
    void consultaLaBandejaDeLaEntidadYNoLaDeUnDonanteConElMismoId() {
        server.expect(requestTo(CONSULTA))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                [{"id":8,"tipo":"ASIGNADA","titulo":"Nueva donación asignada","mensaje":"Se te fue asignada una donación de Arroz",
                  "fechaEmision":"2026-10-10T01:30:00Z","leida":false}]
                """,
                                MediaType.APPLICATION_JSON));

        var avisos = client.obtenerNotificacionesPorEntidad(3L);

        assertEquals(1, avisos.size());
        assertEquals("Nueva donación asignada", avisos.getFirst().getTitulo());
        assertEquals("09/10/2026 22:30", avisos.getFirst().getFecha());
        assertFalse(avisos.getFirst().isLeida());
        server.verify();
    }

    @Test
    void marcadoHacePatchParaLaEntidadYSuFalloSePropaga() {
        server.expect(requestTo(MARCADO))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withNoContent());
        server.expect(requestTo(MARCADO))
                .andExpect(method(HttpMethod.PATCH))
                .andRespond(withServerError());

        client.marcarTodasComoLeidasPorEntidad(3L);
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.marcarTodasComoLeidasPorEntidad(3L));

        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }
}
