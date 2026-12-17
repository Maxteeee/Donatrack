package ar.edu.utn.frba.ddsi.donaciones.clients;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

class NotificacionesAdapterTest {
    @Test
    void guardarEventoNoDependeDeHttpYLaSincronizacionExplicitaSigueDisponible() {
        var contactos = mock(NotificacionesRestAdapter.class);
        var rabbit = mock(OutboxWriter.class);
        var adapter = new NotificacionesOutboxAdapter(rabbit, contactos);
        ReflectionTestUtils.setField(adapter, "exchange", "notificaciones.exchange");
        ReflectionTestUtils.setField(adapter, "routingKey", "notificacion.donaciones");
        var entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(1L);
        adapter.enviarNotificacion(
                entidad,
                new ContenidoNotificacionDTO(
                        TipoNotificacion.EN_CAMINO, "En camino", "Mensaje", Instant.now()));
        verifyNoInteractions(contactos);
        verify(rabbit)
                .append(
                        any(UUID.class),
                        any(NotificacionDTO.class),
                        eq("notificaciones.exchange"),
                        eq("notificacion.donaciones"));
        adapter.sincronizarContactoEntidadBeneficiaria(entidad);
        verify(contactos).sincronizarContactoEntidadBeneficiaria(entidad);
    }

    @Test
    void outboxDistingueDonanteYEntidadConElMismoIdYConservaMetadatos() {
        var rabbit = mock(OutboxWriter.class);
        var contactos = mock(NotificacionesRestAdapter.class);
        var adapter = new NotificacionesOutboxAdapter(rabbit, contactos);
        ReflectionTestUtils.setField(adapter, "exchange", "notificaciones.exchange");
        ReflectionTestUtils.setField(adapter, "routingKey", "notificacion.donaciones");
        var donante = mock(Donante.class);
        when(donante.getId()).thenReturn(1L);
        var entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(1L);
        var contenido =
                new ContenidoNotificacionDTO(
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        Instant.parse("2026-10-10T01:30:00Z"));
        adapter.enviarNotificacion(donante, contenido);
        adapter.enviarNotificacion(entidad, contenido);
        verifyNoInteractions(contactos);
        var captor = ArgumentCaptor.forClass(NotificacionDTO.class);
        verify(rabbit, times(2))
                .append(
                        any(UUID.class),
                        captor.capture(),
                        eq("notificaciones.exchange"),
                        eq("notificacion.donaciones"));
        assertNotNull(captor.getAllValues().get(0).eventId());
        assertNotNull(captor.getAllValues().get(1).eventId());
        assertNotEquals(
                captor.getAllValues().get(0).eventId(), captor.getAllValues().get(1).eventId());
        assertEquals(
                new NotificacionDTO(
                        TipoDestinatario.DONANTE,
                        1L,
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision(),
                        captor.getAllValues().get(0).eventId()),
                captor.getAllValues().get(0));
        assertEquals(
                new NotificacionDTO(
                        TipoDestinatario.ENTIDAD_BENEFICIARIA,
                        1L,
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision(),
                        captor.getAllValues().get(1).eventId()),
                captor.getAllValues().get(1));
    }

    @Test
    void restSincronizaAmbosTiposSinMandarUnaClaveInterna() {
        var rest = new RestTemplate();
        var server = MockRestServiceServer.bindTo(rest).build();
        var adapter = new NotificacionesRestAdapter(rest);
        ReflectionTestUtils.setField(adapter, "baseUrl", "http://notificaciones");
        var donante = mock(Donante.class);
        when(donante.getId()).thenReturn(1L);
        when(donante.nombre()).thenReturn("Ana");
        when(donante.getMedioDefault())
                .thenReturn(new MedioDeContacto("ana@example.com", TipoMedio.EMAIL, true));
        var entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(1L);
        when(entidad.getRazonSocial()).thenReturn("Comedor");
        when(entidad.getTelefono())
                .thenReturn(new MedioDeContacto("+5491112345678", TipoMedio.TELEFONO, true));
        server.expect(requestTo("http://notificaciones/contactos"))
                .andExpect(jsonPath("$.destinatarioTipo").value("DONANTE"))
                .andExpect(jsonPath("$.destinatarioId").value(1))
                .andExpect(jsonPath("$.userID").doesNotExist())
                .andExpect(jsonPath("$.medio").value("EMAIL"))
                .andRespond(withSuccess());
        server.expect(requestTo("http://notificaciones/contactos"))
                .andExpect(jsonPath("$.destinatarioTipo").value("ENTIDAD_BENEFICIARIA"))
                .andExpect(jsonPath("$.destinatarioId").value(1))
                .andExpect(jsonPath("$.userID").doesNotExist())
                .andExpect(jsonPath("$.medio").value("TELEFONO"))
                .andRespond(withSuccess());
        adapter.sincronizarContactoDonante(donante);
        adapter.sincronizarContactoEntidadBeneficiaria(entidad);
        server.verify();
    }
}
