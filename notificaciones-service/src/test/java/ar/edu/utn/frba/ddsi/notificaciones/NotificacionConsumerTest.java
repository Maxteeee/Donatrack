package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.messaging.NotificacionConsumer;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class NotificacionConsumerTest {
    @Test
    void conservaEventIdYMessageIdPersistenteEnLaColaDeFallos() {
        var eventId = java.util.UUID.randomUUID();
        var identified =
                new NotificacionRequest(
                        TipoDestinatario.DONANTE,
                        1L,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        Instant.now(),
                        eventId);
        doThrow(new IllegalStateException("Fallo de persistencia"))
                .when(service)
                .procesarEnvio(identified);
        doAnswer(
                        inv -> {
                            var converter =
                                    new org.springframework.amqp.support.converter
                                            .JacksonJsonMessageConverter();
                            var message =
                                    converter.toMessage(
                                            inv.getArgument(2),
                                            new org.springframework.amqp.core.MessageProperties());
                            message =
                                    inv.<MessagePostProcessor>getArgument(3)
                                            .postProcessMessage(message);
                            org.junit.jupiter.api.Assertions.assertEquals(
                                    eventId.toString(),
                                    message.getMessageProperties().getMessageId());
                            org.junit.jupiter.api.Assertions.assertEquals(
                                    org.springframework.amqp.core.MessageDeliveryMode.PERSISTENT,
                                    message.getMessageProperties().getDeliveryMode());
                            var json =
                                    tools.jackson.databind.json.JsonMapper.builder()
                                            .build()
                                            .readTree(message.getBody());
                            org.junit.jupiter.api.Assertions.assertEquals(
                                    eventId.toString(), json.get("eventId").asText());
                            inv.<CorrelationData>getArgument(4)
                                    .getFuture()
                                    .complete(new CorrelationData.Confirm(true, null));
                            return null;
                        })
                .when(rabbit)
                .convertAndSend(
                        eq(""),
                        eq("notificaciones.failed.queue"),
                        eq(identified),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class));
        consumer.recibirNotificacion(identified);
    }

    private final NotificadorService service = mock(NotificadorService.class);
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final NotificacionConsumer consumer =
            new NotificacionConsumer(service, rabbit, "notificaciones.failed.queue");
    private final NotificacionRequest request =
            new NotificacionRequest(
                    TipoDestinatario.DONANTE,
                    1L,
                    TipoNotificacion.ASIGNADA,
                    "Asignada",
                    "Mensaje",
                    Instant.parse("2026-10-12T01:00:00Z"));

    @Test
    void confirmaElMensajeCuandoElProcesamientoTermina() {
        consumer.recibirNotificacion(request);
        verify(service).procesarEnvio(request);
        verifyNoInteractions(rabbit);
    }

    @Test
    void estacionaLaNotificacionSiElProcesamientoFallaYRabbitConfirmaElResguardo() {
        doThrow(new IllegalStateException("Fallo de persistencia"))
                .when(service)
                .procesarEnvio(request);
        doAnswer(
                        invocation -> {
                            CorrelationData confirmation = invocation.getArgument(4);
                            confirmation
                                    .getFuture()
                                    .complete(new CorrelationData.Confirm(true, null));
                            return null;
                        })
                .when(rabbit)
                .convertAndSend(
                        eq(""),
                        eq("notificaciones.failed.queue"),
                        eq(request),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class));

        consumer.recibirNotificacion(request);

        verify(rabbit)
                .convertAndSend(
                        eq(""),
                        eq("notificaciones.failed.queue"),
                        eq(request),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class));
    }

    @Test
    void rechazaElOriginalSiNoPuedeResguardarElMensajeFallido() {
        doThrow(new IllegalStateException("Fallo de persistencia"))
                .when(service)
                .procesarEnvio(request);
        doThrow(new AmqpException("Broker no disponible"))
                .when(rabbit)
                .convertAndSend(
                        eq(""),
                        eq("notificaciones.failed.queue"),
                        eq(request),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class));

        assertThrows(IllegalStateException.class, () -> consumer.recibirNotificacion(request));
    }

    @Test
    void rechazaElOriginalSiRabbitNiegaLaPublicacionDeResguardo() {
        doThrow(new IllegalStateException("Fallo de persistencia"))
                .when(service)
                .procesarEnvio(request);
        doAnswer(
                        invocation -> {
                            CorrelationData confirmation = invocation.getArgument(4);
                            confirmation
                                    .getFuture()
                                    .complete(new CorrelationData.Confirm(false, "No enrutado"));
                            return null;
                        })
                .when(rabbit)
                .convertAndSend(
                        eq(""),
                        eq("notificaciones.failed.queue"),
                        eq(request),
                        any(MessagePostProcessor.class),
                        any(CorrelationData.class));

        assertThrows(IllegalStateException.class, () -> consumer.recibirNotificacion(request));
    }
}
