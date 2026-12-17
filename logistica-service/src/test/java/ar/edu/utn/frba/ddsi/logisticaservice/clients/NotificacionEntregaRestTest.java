package ar.edu.utn.frba.ddsi.logisticaservice.clients;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.TipoNotificacion;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class NotificacionEntregaRestTest {
    @Test
    void enviaElLoteAlContratoNuevoSinConfundirIdsDeSegmentoYEntidad() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var adapter = new DonacionesRestAdapter(builder, "token-interno-de-prueba");
        ReflectionTestUtils.setField(adapter, "baseUrl", "http://donaciones");
        server.expect(requestTo("http://donaciones/notificaciones-logistica"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        header(
                                InternalTokenOrAdminAuthorizationManager.HEADER,
                                "token-interno-de-prueba"))
                .andExpect(jsonPath("$.donacionIds[0]").value(10))
                .andExpect(jsonPath("$.donacionIds[1]").value(11))
                .andExpect(jsonPath("$.entidadId").value(50))
                .andExpect(jsonPath("$.tipo").value("RECEPCION_CONFIRMADA"))
                .andExpect(jsonPath("$.titulo").value("Recepción confirmada"))
                .andExpect(jsonPath("$.mensaje").value("Mensaje"))
                .andExpect(jsonPath("$.fechaEmision").value("2026-10-10T01:30:00Z"))
                .andRespond(withSuccess());
        adapter.enviarNotificacionDeEntrega(
                new NotificacionEntregaRequestDTO(
                        List.of(10L, 11L),
                        50L,
                        TipoNotificacion.RECEPCION_CONFIRMADA,
                        "Recepción confirmada",
                        "Mensaje",
                        Instant.parse("2026-10-10T01:30:00Z")));
        server.verify();
    }
}
