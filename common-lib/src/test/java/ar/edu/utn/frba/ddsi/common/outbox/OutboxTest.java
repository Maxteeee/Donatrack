package ar.edu.utn.frba.ddsi.common.outbox;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.*;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.TransactionTemplate;

class OutboxTest {
    JdbcTemplate jdbc;
    DataSourceTransactionManager manager;
    TransactionTemplate tx;
    OutboxStore store;
    OutboxWriter writer;
    RabbitTemplate rabbit;
    SimpleMeterRegistry meters;
    Clock clock = Clock.fixed(Instant.parse("2026-11-10T12:00:00Z"), ZoneOffset.UTC);

    public record Payload(UUID eventId, String mensaje) {}

    @BeforeEach
    void setup() {
        var ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        new ResourceDatabasePopulator(new ClassPathResource("db/outbox.sql")).execute(ds);
        jdbc = new JdbcTemplate(ds);
        jdbc.execute("CREATE TABLE business_write (id INT PRIMARY KEY)");
        manager = new DataSourceTransactionManager(ds);
        tx = new TransactionTemplate(manager);
        store = new OutboxStore(jdbc);
        var target = new OutboxWriter(store, new JacksonJsonMessageConverter(), clock);
        var factory = new ProxyFactory(target);
        factory.addAdvice(
                new TransactionInterceptor(manager, new AnnotationTransactionAttributeSource()));
        writer = (OutboxWriter) factory.getProxy();
        rabbit = mock(RabbitTemplate.class);
        meters = new SimpleMeterRegistry();
    }

    OutboxPublisher publisher(int batchSize, long timeout) {
        return new OutboxPublisher(
                store,
                rabbit,
                manager,
                clock,
                batchSize,
                timeout,
                meters.counter("outbox.publish.failures"));
    }

    UUID append() {
        var id = UUID.randomUUID();
        tx.executeWithoutResult(
                s -> writer.append(id, new Payload(id, "Contenido original"), "exchange", "key"));
        return id;
    }

    void confirms(boolean ack) {
        doAnswer(
                        inv -> {
                            inv.<CorrelationData>getArgument(3)
                                    .getFuture()
                                    .complete(new CorrelationData.Confirm(ack, null));
                            return null;
                        })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
    }

    @Test
    void datosYEventoConfirmanOReviertenJuntosSinLlamarAlBroker() {
        tx.executeWithoutResult(
                s -> {
                    jdbc.update("INSERT INTO business_write VALUES (1)");
                    var id = UUID.randomUUID();
                    writer.append(id, new Payload(id, "Mensaje"), "exchange", "key");
                });
        assertEquals(1, store.pending());
        assertThrows(
                IllegalStateException.class,
                () ->
                        tx.executeWithoutResult(
                                s -> {
                                    jdbc.update("INSERT INTO business_write VALUES (2)");
                                    var id = UUID.randomUUID();
                                    writer.append(id, new Payload(id, "Otro"), "exchange", "key");
                                    throw new IllegalStateException("Falla posterior al evento");
                                }));
        assertEquals(1, store.pending());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM business_write", Integer.class));
        verifyNoInteractions(rabbit);
    }

    @Test
    void exigeTransaccionDeEscrituraYRevierteAnteErrorDeSerializacion() {
        var id = UUID.randomUUID();
        assertThrows(
                IllegalTransactionStateException.class,
                () -> writer.append(id, new Payload(id, "Mensaje"), "exchange", "key"));
        tx.setReadOnly(true);
        assertThrows(
                IllegalStateException.class,
                () ->
                        tx.executeWithoutResult(
                                s ->
                                        writer.append(
                                                id,
                                                new Payload(id, "Mensaje"),
                                                "exchange",
                                                "key")));
        tx.setReadOnly(false);
        var badConverter = mock(JacksonJsonMessageConverter.class);
        when(badConverter.toMessage(any(), any(MessageProperties.class)))
                .thenThrow(new IllegalArgumentException("JSON inválido"));
        var badWriter = new OutboxWriter(store, badConverter, clock);
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        tx.executeWithoutResult(
                                s -> {
                                    jdbc.update("INSERT INTO business_write VALUES (3)");
                                    badWriter.append(
                                            id, new Payload(id, "Mensaje"), "exchange", "key");
                                }));
        assertEquals(0, store.pending());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM business_write", Integer.class));
    }

    @Test
    void publicaFotografiaJsonPersistenteConIdentificadorYMarcaSoloTrasAck() {
        var id = append();
        var sent = new AtomicReference<Message>();
        doAnswer(
                        inv -> {
                            assertEquals(1, store.pending());
                            sent.set(inv.getArgument(2));
                            inv.<CorrelationData>getArgument(3)
                                    .getFuture()
                                    .complete(new CorrelationData.Confirm(true, null));
                            return null;
                        })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        publisher(50, 100).publishPending();
        assertEquals(0, store.pending());
        assertEquals(id.toString(), sent.get().getMessageProperties().getMessageId());
        assertEquals(
                MessageDeliveryMode.PERSISTENT,
                sent.get().getMessageProperties().getDeliveryMode());
        var json =
                tools.jackson.databind.json.JsonMapper.builder()
                        .build()
                        .readTree(sent.get().getBody());
        assertEquals(id.toString(), json.get("eventId").asText());
        assertEquals("Contenido original", json.get("mensaje").asText());
    }

    @Test
    void nackTimeoutYDevolucionMantienenPendientesYNoBloqueanOtrosEventos() {
        append();
        append();
        confirms(false);
        publisher(50, 100).publishPending();
        assertEquals(2, store.pending());
        assertEquals(2d, meters.counter("outbox.publish.failures").count());
        assertEquals(
                LocalDateTime.now(clock).plusSeconds(5),
                jdbc.queryForObject(
                        "SELECT MIN(next_attempt_at) FROM outbox_event", LocalDateTime.class));
        reset(rabbit);
        publisher(50, 1).publishPending();
        verifyNoInteractions(rabbit); // Aún no llegó el próximo intento.
        jdbc.update("UPDATE outbox_event SET next_attempt_at = ?", LocalDateTime.now(clock));
        publisher(50, 1).publishPending(); // Sin confirmación: timeout.
        assertEquals(2, store.pending());
        jdbc.update("UPDATE outbox_event SET next_attempt_at = ?", LocalDateTime.now(clock));
        doAnswer(
                        inv -> {
                            var c = inv.<CorrelationData>getArgument(3);
                            c.setReturned(
                                    new ReturnedMessage(
                                            inv.getArgument(2),
                                            312,
                                            "NO_ROUTE",
                                            "exchange",
                                            "key"));
                            c.getFuture().complete(new CorrelationData.Confirm(true, null));
                            return null;
                        })
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        publisher(50, 100).publishPending();
        assertEquals(2, store.pending());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM outbox_event WHERE published_at IS NOT NULL",
                        Integer.class));
    }

    @Test
    void nuevoPublicadorRecuperaPendientesYBackoffTieneTope() {
        var id = append();
        doThrow(new IllegalStateException("Broker caído"))
                .when(rabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        publisher(1, 100).publishPending();
        assertEquals(1, store.pending());
        jdbc.update("UPDATE outbox_event SET next_attempt_at = ?", LocalDateTime.now(clock));
        confirms(true);
        publisher(1, 100).publishPending();
        assertEquals(0, store.pending());
        assertEquals(
                2,
                jdbc.queryForObject(
                        "SELECT attempts FROM outbox_event WHERE event_id = ?",
                        Integer.class,
                        id.toString()));
        assertEquals(5, OutboxPublisher.retrySeconds(0));
        assertEquals(10, OutboxPublisher.retrySeconds(1));
        assertEquals(300, OutboxPublisher.retrySeconds(Integer.MAX_VALUE));
    }
}
