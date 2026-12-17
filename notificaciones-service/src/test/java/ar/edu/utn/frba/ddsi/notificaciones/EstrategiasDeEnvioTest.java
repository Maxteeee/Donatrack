package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.MedioContacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoMedio;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionMail;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionSMS;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionWhatsApp;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS.SmsAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP.WhatsAppAdapter;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class EstrategiasDeEnvioTest {
    private static final String TELEFONO = "+5491122334455";

    @Test
    void elRespaldoGeneraUnAvisoSinExponerElMensajeDelProveedor() throws Exception {
        SmsAdapter principal = mock(SmsAdapter.class);
        SmsAdapter respaldo = mock(SmsAdapter.class);
        doThrow(new IllegalStateException("Rechazo para " + TELEFONO + ": token=secreto"))
                .when(principal)
                .enviarSms(anyString(), anyString());
        Logger logger = (Logger) LoggerFactory.getLogger(EstrategiaNotificacionSMS.class);
        ListAppender<ILoggingEvent> captura = new ListAppender<>();
        captura.start();
        logger.addAppender(captura);
        try {
            assertTrue(
                    new EstrategiaNotificacionSMS(principal, respaldo)
                            .enviar(notificacion(TipoMedio.TELEFONO)));
            var avisos = captura.list.stream().filter(e -> e.getLevel() == Level.WARN).toList();
            org.junit.jupiter.api.Assertions.assertEquals(1, avisos.size());
            String mensaje = avisos.getFirst().getFormattedMessage();
            assertTrue(mensaje.contains("se intenta respaldo"));
            assertFalse(mensaje.contains(TELEFONO));
            assertFalse(mensaje.contains("secreto"));
            org.junit.jupiter.api.Assertions.assertNull(avisos.getFirst().getThrowableProxy());
        } finally {
            logger.detachAppender(captura);
            captura.stop();
        }
    }

    @Test
    void smsUsaElRespaldoCuandoFallaElPrincipal() throws Exception {
        SmsAdapter principal = mock(SmsAdapter.class);
        SmsAdapter respaldo = mock(SmsAdapter.class);
        doThrow(new IllegalStateException("Sin saldo"))
                .when(principal)
                .enviarSms(TELEFONO, "Mensaje");

        assertTrue(
                new EstrategiaNotificacionSMS(principal, respaldo)
                        .enviar(notificacion(TipoMedio.TELEFONO)));

        verify(respaldo).enviarSms(TELEFONO, "Mensaje");
    }

    @Test
    void smsDevuelveFalsoCuandoFallanLosDosProveedores() throws Exception {
        SmsAdapter principal = mock(SmsAdapter.class);
        SmsAdapter respaldo = mock(SmsAdapter.class);
        doThrow(new IllegalStateException("Sin saldo"))
                .when(principal)
                .enviarSms(anyString(), anyString());
        doThrow(new IllegalStateException("Sin saldo"))
                .when(respaldo)
                .enviarSms(anyString(), anyString());

        assertFalse(
                new EstrategiaNotificacionSMS(principal, respaldo)
                        .enviar(notificacion(TipoMedio.TELEFONO)));
    }

    @Test
    void whatsappUsaElRespaldoCuandoFallaElPrincipal() throws Exception {
        WhatsAppAdapter principal = mock(WhatsAppAdapter.class);
        WhatsAppAdapter respaldo = mock(WhatsAppAdapter.class);
        doThrow(new IllegalStateException("Sandbox vencido"))
                .when(principal)
                .enviarWhatsApp(TELEFONO, "Mensaje");

        assertTrue(
                new EstrategiaNotificacionWhatsApp(principal, respaldo)
                        .enviar(notificacion(TipoMedio.WHATSAPP)));

        verify(respaldo).enviarWhatsApp(TELEFONO, "Mensaje");
    }

    @Test
    void whatsappDevuelveFalsoCuandoFallanLosDosProveedores() throws Exception {
        WhatsAppAdapter principal = mock(WhatsAppAdapter.class);
        WhatsAppAdapter respaldo = mock(WhatsAppAdapter.class);
        doThrow(new IllegalStateException("Sandbox vencido"))
                .when(principal)
                .enviarWhatsApp(anyString(), anyString());
        doThrow(new IllegalStateException("Sin sesión"))
                .when(respaldo)
                .enviarWhatsApp(anyString(), anyString());

        assertFalse(
                new EstrategiaNotificacionWhatsApp(principal, respaldo)
                        .enviar(notificacion(TipoMedio.WHATSAPP)));
    }

    @Test
    void mailADireccionDePruebaNoSeIntentaAunqueHayaCuentaConfigurada() {
        Logger logger = (Logger) LoggerFactory.getLogger(EstrategiaNotificacionMail.class);
        Level nivelAnterior = logger.getLevel();
        logger.setLevel(Level.DEBUG);
        ListAppender<ILoggingEvent> captura = new ListAppender<>();
        captura.start();
        logger.addAppender(captura);
        try {
            assertFalse(
                    new EstrategiaNotificacionMail("cuenta@gmail.com", "clave", "cuenta@gmail.com")
                            .enviar(notificacion(TipoMedio.EMAIL, "persona.carga7@example.org")));

            assertEquals(1, captura.list.size());
            assertEquals(Level.DEBUG, captura.list.getFirst().getLevel());
            assertTrue(
                    captura.list.getFirst().getFormattedMessage().contains("dirección de prueba"));
        } finally {
            logger.detachAppender(captura);
            logger.setLevel(nivelAnterior);
            captura.stop();
        }
    }

    @Test
    void reconoceLosDominiosReservadosParaPruebas() {
        for (String direccion :
                List.of(
                        "persona@example.org",
                        "PERSONA@EXAMPLE.COM",
                        "a@mail.example.net",
                        "a@donatrack.test",
                        "a@algo.invalid",
                        "a@equipo.localhost",
                        "a@localhost")) {
            assertTrue(EstrategiaNotificacionMail.esDireccionDePrueba(direccion), direccion);
        }
        for (String direccion :
                List.of(
                        "persona@gmail.com",
                        "a@frba.utn.edu.ar",
                        "a@example.org.ar",
                        "a@notexample.org",
                        "sin-arroba")) {
            assertFalse(EstrategiaNotificacionMail.esDireccionDePrueba(direccion), direccion);
        }
    }

    private Notificacion notificacion(TipoMedio medio) {
        return notificacion(medio, TELEFONO);
    }

    private Notificacion notificacion(TipoMedio medio, String destino) {
        Contacto contacto =
                new Contacto(TipoDestinatario.DONANTE, 1L, "Participante", medio, destino);
        return new Notificacion(
                contacto,
                new MedioContacto(medio, destino),
                TipoNotificacion.ASIGNADA,
                "Asignada",
                "Mensaje",
                Instant.parse("2026-10-10T01:30:00Z"));
    }
}
