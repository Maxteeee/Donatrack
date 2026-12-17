package ar.edu.utn.frba.ddsi.incentivos.messaging;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.EventoDonacionIncentivosDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Procesa los avisos de donaciones registradas y entregadas. Llegan por RabbitMQ para que
 * Donaciones no dependa de que Incentivos esté disponible: si este servicio está caído, los
 * mensajes esperan en la cola y se procesan al volver.
 */
@Component
public class DonacionesConsumer {

    private static final Logger log = LoggerFactory.getLogger(DonacionesConsumer.class);

    private final PerfilService perfilService;
    private final RabbitTemplate rabbitTemplate;
    private final String failedQueue;

    public DonacionesConsumer(
            PerfilService perfilService,
            RabbitTemplate rabbitTemplate,
            @Value("${app.rabbitmq.incentivos.failed-queue}") String failedQueue) {
        this.perfilService = perfilService;
        this.rabbitTemplate = rabbitTemplate;
        this.failedQueue = failedQueue;
    }

    @RabbitListener(queues = "${app.rabbitmq.incentivos.queue}")
    public void recibir(EventoDonacionIncentivosDTO evento) {
        try {
            procesar(evento);
        } catch (Exception e) {
            log.error(
                    "Error procesando aviso de donación: eventId={}, tipo={}, donacionId={}. Se envía a la cola de fallos.",
                    evento.eventId(),
                    evento.tipo(),
                    evento.donacionId(),
                    e);
            aparcar(evento);
        }
    }

    void procesar(EventoDonacionIncentivosDTO evento) {
        switch (evento.tipo()) {
            case REGISTRADA ->
                    perfilService.registrar(
                            evento.donanteId(),
                            new RegistrarDonacionRequestDTO(
                                    evento.donacionId(),
                                    evento.fecha(),
                                    evento.bienes(),
                                    evento.donanteId()));
            case CONFIRMADA -> {
                // Si la confirmación llegara antes que el registro se perdería el progreso:
                // se conserva en la cola de fallos en lugar de ignorarla.
                if (!perfilService.tieneDonacionRegistrada(
                        evento.donanteId(), evento.donacionId())) {
                    throw new IllegalStateException(
                            "La donación todavía no está registrada en incentivos");
                }
                perfilService.confirmar(
                        evento.donanteId(),
                        new ConfirmarDonacionRequestDTO(
                                evento.donacionId(), evento.fecha(), evento.entidadId()));
            }
        }
    }

    private void aparcar(EventoDonacionIncentivosDTO evento) {
        var confirmation = new CorrelationData();
        try {
            rabbitTemplate.convertAndSend(
                    "",
                    failedQueue,
                    evento,
                    message -> {
                        message.getMessageProperties()
                                .setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                        if (evento.eventId() != null) {
                            message.getMessageProperties()
                                    .setMessageId(evento.eventId().toString());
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
            if (parkingError instanceof InterruptedException) Thread.currentThread().interrupt();
            // Sin confirmación de la cola de fallos, el mensaje vuelve a la cola original.
            throw new IllegalStateException(
                    "No se pudo conservar el aviso de donación fallido en RabbitMQ", parkingError);
        }
    }
}
