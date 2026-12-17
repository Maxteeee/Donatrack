package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.notificaciones.controllers.*;
import ar.edu.utn.frba.ddsi.notificaciones.dto.*;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificacionesContratoTest {
    @Test
    void consumeContratoDeDonacionesAunqueSuClaseNoEsteEnElClasspath() {
        var props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader("__TypeId__", "ar.edu.utn.frba.ddsi.donaciones.dto.Client.NotificacionDTO");
        props.setInferredArgumentType(NotificacionRequest.class);
        var message =
                new Message(
                        """
                {"destinatarioTipo":"ENTIDAD_BENEFICIARIA","destinatarioId":1,"tipo":"ASIGNADA",
                 "titulo":"Asignada","mensaje":"Mensaje","fechaEmision":"2026-10-10T01:30:00Z"}
                """
                                .getBytes(StandardCharsets.UTF_8),
                        props);
        var recibido = (NotificacionRequest) new JacksonJsonMessageConverter().fromMessage(message);
        assertEquals(TipoDestinatario.ENTIDAD_BENEFICIARIA, recibido.destinatarioTipo());
        assertEquals(1L, recibido.destinatarioId());
        assertEquals(TipoNotificacion.ASIGNADA, recibido.tipo());
        assertEquals("Asignada", recibido.titulo());
        assertEquals("Mensaje", recibido.mensaje());
        assertEquals(Instant.parse("2026-10-10T01:30:00Z"), recibido.fechaEmision());
    }

    @Test
    void consumeContratoDeIncentivosAunqueSuClaseNoEsteEnElClasspath() {
        var props = new MessageProperties();
        props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        props.setHeader(
                "__TypeId__", "ar.edu.utn.frba.ddsi.incentivos.dto.requests.NotificacionDTO");
        props.setInferredArgumentType(NotificacionRequest.class);
        var message =
                new Message(
                        """
                {"destinatarioTipo":"DONANTE","destinatarioId":501,"tipo":"MISION_CUMPLIDA",
                 "titulo":"Misión cumplida","mensaje":"Logro","fechaEmision":"2026-10-10T01:30:00Z"}
                """
                                .getBytes(StandardCharsets.UTF_8),
                        props);
        var recibido = (NotificacionRequest) new JacksonJsonMessageConverter().fromMessage(message);
        assertEquals(TipoNotificacion.MISION_CUMPLIDA, recibido.tipo());
        assertEquals(TipoDestinatario.DONANTE, recibido.destinatarioTipo());
        assertEquals(501L, recibido.destinatarioId());
        assertEquals(Instant.parse("2026-10-10T01:30:00Z"), recibido.fechaEmision());
    }

    @Test
    void endpointsRecibenIdentidadYMetadatosPorHttp() throws Exception {
        var service = mock(NotificadorService.class);
        var mvc =
                MockMvcBuilders.standaloneSetup(
                                new ContactoController(service), new NotificadorController(service))
                        .build();
        mvc.perform(
                        post("/contactos")
                                .contentType("application/json")
                                .content(
                                        """
                {"destinatarioTipo":"DONANTE","destinatarioId":501,"nombre":"Ana",
                 "medio":"EMAIL","contacto":"ana@example.com"}
                """))
                .andExpect(status().isCreated());
        verify(service)
                .registrarContacto(
                        new SincronizarContactoRequest(
                                TipoDestinatario.DONANTE,
                                501L,
                                "Ana",
                                TipoMedio.EMAIL,
                                "ana@example.com"));
        mvc.perform(
                        post("/notificaciones")
                                .contentType("application/json")
                                .content(
                                        """
                {"destinatarioTipo":"DONANTE","destinatarioId":501,"tipo":"ASIGNADA",
                 "titulo":"Asignada","mensaje":"Mensaje","fechaEmision":"2026-10-10T01:30:00Z"}
                """))
                .andExpect(status().isOk());
        verify(service)
                .procesarEnvio(
                        new NotificacionRequest(
                                TipoDestinatario.DONANTE,
                                501L,
                                TipoNotificacion.ASIGNADA,
                                "Asignada",
                                "Mensaje",
                                Instant.parse("2026-10-10T01:30:00Z")));
    }
}
