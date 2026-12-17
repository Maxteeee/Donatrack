package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.IEstrategiaNotificacion;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;

class NotiSenderTest {

    @Test
    void marcaEnviadaSoloCuandoLaEstrategiaConfirmaElEnvio() {
        IEstrategiaNotificacion estrategia = mock(IEstrategiaNotificacion.class);
        NotiSender sender = new NotiSender(Map.of(TipoMedio.EMAIL, estrategia));
        Notificacion notificacion = notificacion();

        when(estrategia.enviar(notificacion)).thenReturn(false);
        sender.enviarNotificacion(notificacion);
        assertFalse(notificacion.getEnviada());

        when(estrategia.enviar(notificacion)).thenReturn(true);
        sender.enviarNotificacion(notificacion);
        assertTrue(notificacion.getEnviada());
    }

    @Test
    void noPropagaElFalloDelProveedor() {
        IEstrategiaNotificacion estrategia = mock(IEstrategiaNotificacion.class);
        NotiSender sender = new NotiSender(Map.of(TipoMedio.EMAIL, estrategia));
        Notificacion notificacion = notificacion();

        when(estrategia.enviar(notificacion))
                .thenThrow(new IllegalStateException("Proveedor caído"));

        assertDoesNotThrow(() -> sender.enviarNotificacion(notificacion));
        assertFalse(notificacion.getEnviada());
    }

    @Test
    void noFallaSiNoHayEstrategiaParaElMedio() {
        NotiSender sender = new NotiSender(Map.of());
        Notificacion notificacion = notificacion();

        assertDoesNotThrow(() -> sender.enviarNotificacion(notificacion));
        assertFalse(notificacion.getEnviada());
    }

    private Notificacion notificacion() {
        Contacto contacto =
                new Contacto(
                        TipoDestinatario.DONANTE,
                        1L,
                        "Participante",
                        TipoMedio.EMAIL,
                        "participante@example.com");
        return new Notificacion(
                contacto,
                new MedioContacto(TipoMedio.EMAIL, "participante@example.com"),
                TipoNotificacion.ASIGNADA,
                "Asignada",
                "Mensaje",
                Instant.parse("2026-10-10T01:30:00Z"));
    }
}
