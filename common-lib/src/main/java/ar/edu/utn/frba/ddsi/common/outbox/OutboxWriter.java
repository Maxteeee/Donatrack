package ar.edu.utn.frba.ddsi.common.outbox;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

public class OutboxWriter {
    private final OutboxStore store;
    private final MessageConverter converter;
    private final Clock clock;

    public OutboxWriter(OutboxStore store, MessageConverter converter, Clock clock) {
        this.store = store;
        this.converter = converter;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void append(UUID eventId, Object payload, String exchange, String routingKey) {
        if (TransactionSynchronizationManager.isCurrentTransactionReadOnly()) {
            throw new IllegalStateException("Outbox requiere una transacción de escritura");
        }
        var json = converter.toMessage(payload, new MessageProperties());
        store.insert(
                eventId.toString(),
                new String(json.getBody(), StandardCharsets.UTF_8),
                exchange,
                routingKey,
                LocalDateTime.now(clock));
        LoggerFactory.getLogger(getClass())
                .info("Evento de notificación guardado en outbox: eventId={}", eventId);
    }
}
