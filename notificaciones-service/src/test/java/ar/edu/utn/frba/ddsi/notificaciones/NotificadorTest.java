package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessRuleException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.MedioContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.NotiSender;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoMedio;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoNotificacion;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

public class NotificadorTest {

    @Test
    void notificar_DeberiaArmarLaNotificacionYDelegarlaAlSender() {
        NotiSender senderMock = mock(NotiSender.class);
        Notificador notificador = new Notificador(senderMock);

        Contacto contacto =
                new Contacto(
                        TipoDestinatario.DONANTE,
                        1L,
                        "Clean_Washer",
                        TipoMedio.WHATSAPP,
                        "+5491122334455");
        MedioContacto medioWpp = new MedioContacto(TipoMedio.WHATSAPP, "+5491122334455");
        String mensajeEsperado = "Aprobame el PR Scrum Master";

        Notificacion aviso =
                new Notificacion(
                        contacto,
                        medioWpp,
                        TipoNotificacion.ASIGNADA,
                        "Donación asignada",
                        mensajeEsperado,
                        Instant.parse("2026-10-10T01:30:00Z"));
        notificador.notificar(aviso);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(senderMock, times(1)).enviarNotificacion(captor.capture());

        Notificacion notificacionAtrapada = captor.getValue();
        assertSame(aviso, notificacionAtrapada);

        assertNotNull(notificacionAtrapada, "La notificación no debería ser nula");
        assertEquals(
                mensajeEsperado,
                notificacionAtrapada.getMensaje(),
                "El mensaje se perdió o modificó en el camino");
        assertEquals(
                TipoMedio.WHATSAPP,
                notificacionAtrapada.getMedio().getTipo(),
                "El medio de contacto asignado es incorrecto");
    }

    @Test
    void alCrearContactoSinNombre_DeberiaLanzarExcepcion() {
        BusinessRuleException excepcion =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Contacto(
                                        TipoDestinatario.DONANTE,
                                        1L,
                                        "",
                                        TipoMedio.EMAIL,
                                        "usuario@test.com"));

        assertEquals("El nombre del contacto no puede estar vacío", excepcion.getMessage());
    }

    @Test
    void alCrearMedioContactoSinTipo_DeberiaLanzarExcepcion() {
        BusinessRuleException excepcion =
                assertThrows(
                        BusinessRuleException.class,
                        () -> new MedioContacto(null, "+5491122334455"));

        assertEquals("El tipo de medio no puede ser nulo", excepcion.getMessage());
    }

    @Test
    void notificacionSinContactoNiMedioEsValidaYNoInvocaElSender() {
        var sender = mock(NotiSender.class);
        var aviso =
                new Notificacion(
                        TipoDestinatario.ENTIDAD_BENEFICIARIA,
                        1L,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        Instant.now());
        new Notificador(sender).notificar(aviso);
        org.mockito.Mockito.verifyNoInteractions(sender);
        assertEquals(1L, aviso.getDestinatarioId());
        assertFalse(aviso.getLeida());
        assertFalse(aviso.getEnviada());
    }

    @Test
    void sinIdentidadSeRechazaLaNotificacion() {
        assertThrows(
                BusinessRuleException.class,
                () ->
                        new Notificacion(
                                TipoDestinatario.DONANTE,
                                null,
                                TipoNotificacion.ASIGNADA,
                                "Título",
                                "Mensaje",
                                Instant.now()));
    }

    @Test
    void alEnviarNotificacion_DeberiaCambiarElEstadoAEnviada() {
        Contacto contacto =
                new Contacto(
                        TipoDestinatario.DONANTE,
                        1L,
                        "Clean_Washer",
                        TipoMedio.WHATSAPP,
                        "+5491122334455");
        MedioContacto medioWpp = new MedioContacto(TipoMedio.WHATSAPP, "+5491122334455");
        String mensaje = "Aprobame el PR por favor";

        Notificacion notificacion =
                new Notificacion(
                        contacto,
                        medioWpp,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        mensaje,
                        Instant.now());

        assertFalse(
                notificacion.getEnviada(), "La notificación debería arrancar con enviada = false");

        notificacion.marcarComoEnviada();

        assertTrue(
                notificacion.getEnviada(),
                "Después del envío, la notificación debería estar marcada como enviada (true)");
    }
}
