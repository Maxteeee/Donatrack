package ar.edu.utn.frba.ddsi.incentivos.clients;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Notificacion.NotificacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.json.JsonMapper;

class NotificacionesAdapterTest {
    @ParameterizedTest
    @EnumSource(
            value = TipoNotificacion.class,
            names = {"MISION_CUMPLIDA", "CAMBIO_CATEGORIA"})
    void productorOutboxGuardaIdentidadExternaYContratoCompleto(TipoNotificacion tipo) {
        var perfil = mock(Perfil.class);
        when(perfil.getDonanteId()).thenReturn(501L);
        var rabbit = mock(OutboxWriter.class);
        var adapter = new NotificacionesOutboxAdapter(rabbit, new NotificacionMapper());
        ReflectionTestUtils.setField(adapter, "exchange", "notificaciones.exchange");
        ReflectionTestUtils.setField(adapter, "routingKey", "notificacion.incentivos");
        var contenido =
                new ContenidoNotificacionDTO(
                        tipo, "Logro", "Mensaje", Instant.parse("2026-10-10T01:30:00Z"));
        adapter.enviarNotificacion(perfil, contenido);
        var captor = ArgumentCaptor.forClass(NotificacionDTO.class);
        verify(rabbit)
                .append(
                        any(UUID.class),
                        captor.capture(),
                        eq("notificaciones.exchange"),
                        eq("notificacion.incentivos"));
        var dto = captor.getValue();
        assertNotNull(dto.eventId());
        assertEquals(TipoDestinatario.DONANTE, dto.destinatarioTipo());
        assertEquals(501L, dto.destinatarioId());
        var message = new JacksonJsonMessageConverter().toMessage(dto, new MessageProperties());
        var json = JsonMapper.builder().build().readTree(message.getBody());
        assertEquals(dto.eventId().toString(), json.get("eventId").asText());
        assertEquals("DONANTE", json.get("destinatarioTipo").asText());
        assertEquals(501L, json.get("destinatarioId").asLong());
        assertEquals(tipo.name(), json.get("tipo").asText());
        assertEquals("Logro", json.get("titulo").asText());
        assertEquals("Mensaje", json.get("mensaje").asText());
        assertEquals("2026-10-10T01:30:00Z", json.get("fechaEmision").asText());
    }
}
