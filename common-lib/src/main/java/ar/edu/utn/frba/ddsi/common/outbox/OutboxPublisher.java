package ar.edu.utn.frba.ddsi.common.outbox;

import io.micrometer.core.instrument.Counter;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxStore store;
    private final RabbitTemplate rabbit;
    private final TransactionTemplate tx;
    private final Clock clock;
    private final int batchSize;
    private final long confirmTimeoutMs;
    private final Counter failures;

    public OutboxPublisher(
            OutboxStore store,
            RabbitTemplate rabbit,
            PlatformTransactionManager manager,
            Clock clock,
            int batchSize,
            long confirmTimeoutMs,
            Counter failures) {
        if (batchSize <= 0 || confirmTimeoutMs <= 0)
            throw new IllegalArgumentException("Configuración outbox inválida");
        this.store = store;
        this.rabbit = rabbit;
        this.clock = clock;
        this.batchSize = batchSize;
        this.confirmTimeoutMs = confirmTimeoutMs;
        this.failures = failures;
        this.tx = new TransactionTemplate(manager);
        this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Scheduled(fixedDelayString = "${app.outbox.interval-ms:2000}")
    public void publishPending() {
        for (int i = 0; i < batchSize && !Thread.currentThread().isInterrupted(); i++) {
            try {
                if (!Boolean.TRUE.equals(tx.execute(status -> publishOne()))) return;
            } catch (RuntimeException ex) {
                failures.increment();
                // Una falla de BD revierte la transacción; el evento conserva su estado pendiente.
                log.warn("No se pudo procesar outbox: errorTipo={}", ex.getClass().getSimpleName());
                return;
            }
        }
    }

    private boolean publishOne() {
        var pending = store.lockNext(LocalDateTime.now(clock));
        if (pending.isEmpty()) return false;
        var event = pending.get();
        try {
            var properties = new MessageProperties();
            properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
            properties.setContentEncoding(StandardCharsets.UTF_8.name());
            properties.setMessageId(event.id());
            properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
            var correlation = new CorrelationData();
            rabbit.send(
                    event.exchange(),
                    event.routingKey(),
                    new Message(event.payload().getBytes(StandardCharsets.UTF_8), properties),
                    correlation);
            var confirm = correlation.getFuture().get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (!confirm.ack() || correlation.getReturned() != null) {
                throw new IllegalStateException("Publicación no confirmada o sin ruta");
            }
        } catch (Exception ex) {
            if (ex instanceof InterruptedException) Thread.currentThread().interrupt();
            failures.increment();
            // No almacenar mensajes del proveedor: pueden contener el payload o credenciales.
            store.failed(
                    event.id(),
                    LocalDateTime.now(clock).plusSeconds(retrySeconds(event.attempts())),
                    ex.getClass().getSimpleName());
            log.warn(
                    "Publicación pendiente de reintento: eventId={}, intento={}, errorTipo={}",
                    event.id(),
                    event.attempts() + 1,
                    ex.getClass().getSimpleName());
            return true;
        }
        // Fuera del catch: si falla esta escritura, la publicación queda pendiente y se deduplica
        // al recibir.
        store.published(event.id(), LocalDateTime.now(clock));
        log.info("Evento publicado en RabbitMQ: eventId={}", event.id());
        return true;
    }

    static long retrySeconds(int previousAttempts) {
        return Math.min(300, 5L << Math.min(previousAttempts, 6));
    }
}
