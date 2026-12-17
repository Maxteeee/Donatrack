package ar.edu.utn.frba.ddsi.notificaciones.messaging;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class NotificacionConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificacionConsumer.class);

    private final NotificadorService notificadorService;
    private final RabbitTemplate rabbitTemplate;
    private final String failedQueue;

    public NotificacionConsumer(
            NotificadorService notificadorService,
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.failed-queue}") String failedQueue) {
        this.notificadorService = notificadorService;
        this.rabbitTemplate = rabbitTemplate;
        this.failedQueue = failedQueue;
    }

    @RabbitListener(queues = "${app.rabbitmq.queue}")
    public void recibirNotificacion(NotificacionRequest request) {
        log.debug("Mensaje recibido de la cola para destinatario: {}", request.destinatarioId());
        try {
            notificadorService.procesarEnvio(request);
        } catch (Exception e) {
            log.error(
                    "Error procesando notificación para {} {}. Se envía a la cola de fallos.",
                    request.destinatarioTipo(),
                    request.destinatarioId(),
                    e);
            var confirmation = new CorrelationData();
            try {
                rabbitTemplate.convertAndSend(
                        "",
                        failedQueue,
                        request,
                        message -> {
                            message.getMessageProperties()
                                    .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                            if (request.eventId() != null) {
                                message.getMessageProperties()
                                        .setMessageId(request.eventId().toString());
                            }
                            return message;
                        },
                        confirmation);
                var result = confirmation.getFuture().get(10, TimeUnit.SECONDS);
                if (!result.ack() || confirmation.getReturned() != null) {
                    throw new IllegalStateException(
                            "RabbitMQ no confirmó el mensaje en la cola de fallos");
                }
            } catch (Exception parkingError) {
                if (parkingError instanceof InterruptedException)
                    Thread.currentThread().interrupt();
                throw new IllegalStateException(
                        "No se pudo conservar la notificación fallida en RabbitMQ", parkingError);
            }
        }
    }
}
