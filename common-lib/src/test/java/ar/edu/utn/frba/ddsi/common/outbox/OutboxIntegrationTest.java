package ar.edu.utn.frba.ddsi.common.outbox;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.mysql.cj.jdbc.MysqlDataSource;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/** MySQL real para FOR UPDATE SKIP LOCKED; broker real para confirms y returns. */
@Testcontainers(disabledWithoutDocker = true)
class OutboxIntegrationTest {
    @Container static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.0.44");

    @Container
    static final RabbitMQContainer BROKER = new RabbitMQContainer("rabbitmq:3.13-management");

    JdbcTemplate jdbc;
    OutboxStore store;
    DataSourceTransactionManager manager;
    CachingConnectionFactory connection;
    RabbitTemplate rabbit;
    String queue;
    Clock clock = Clock.systemUTC();
    SimpleMeterRegistry meters;

    @BeforeEach
    void setup() throws Exception {
        var ds = new MysqlDataSource();
        ds.setURL(MYSQL.getJdbcUrl());
        ds.setUser(MYSQL.getUsername());
        ds.setPassword(MYSQL.getPassword());
        new ResourceDatabasePopulator(new ClassPathResource("db/outbox.sql")).execute(ds);
        jdbc = new JdbcTemplate(ds);
        jdbc.update("DELETE FROM outbox_event");
        store = new OutboxStore(jdbc);
        manager = new DataSourceTransactionManager(ds);
        connection = new CachingConnectionFactory(BROKER.getHost(), BROKER.getAmqpPort());
        connection.setUsername(BROKER.getAdminUsername());
        connection.setPassword(BROKER.getAdminPassword());
        connection.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        connection.setPublisherReturns(true);
        rabbit = new RabbitTemplate(connection);
        rabbit.setMandatory(true);
        var admin = new RabbitAdmin(connection);
        queue = "outbox.test." + UUID.randomUUID();
        admin.declareQueue(new org.springframework.amqp.core.Queue(queue, true));
        meters = new SimpleMeterRegistry();
    }

    @AfterEach
    void close() {
        if (connection != null) {
            new RabbitAdmin(connection).deleteQueue(queue);
            connection.destroy();
        }
        if (meters != null) meters.close();
    }

    UUID append(String routingKey) {
        var id = UUID.randomUUID();
        new TransactionTemplate(manager)
                .executeWithoutResult(
                        s ->
                                store.insert(
                                        id.toString(),
                                        "{\"eventId\":\"" + id + "\",\"mensaje\":\"Aviso\"}",
                                        "",
                                        routingKey,
                                        LocalDateTime.now(clock)));
        return id;
    }

    OutboxPublisher publisher(RabbitTemplate template, int batch) {
        return new OutboxPublisher(
                store,
                template,
                manager,
                clock,
                batch,
                10000,
                meters.counter("outbox.publish.failures"));
    }

    @Test
    void brokerNoDisponibleConservaPendienteYNuevoPublicadorLoRecupera() {
        var id = append(queue);
        var offline = new CachingConnectionFactory("127.0.0.1", 1);
        try {
            publisher(new RabbitTemplate(offline), 1).publishPending();
            assertEquals(1, store.pending());
        } finally {
            offline.destroy();
        }
        jdbc.update("UPDATE outbox_event SET next_attempt_at = ?", LocalDateTime.now(clock));
        publisher(rabbit, 50).publishPending();
        assertEquals(0, store.pending());
        var message = rabbit.receive(queue, 5000);
        assertNotNull(message);
        assertEquals(id.toString(), message.getMessageProperties().getMessageId());
        assertEquals(
                MessageDeliveryMode.PERSISTENT,
                message.getMessageProperties().getReceivedDeliveryMode());
        assertTrue(new String(message.getBody(), StandardCharsets.UTF_8).contains(id.toString()));
    }

    @Test
    void ackDeMensajeSinRutaNoMarcaPublicado() {
        append("cola.inexistente." + UUID.randomUUID());
        publisher(rabbit, 1).publishPending();
        assertEquals(1, store.pending());
        assertEquals(1, jdbc.queryForObject("SELECT attempts FROM outbox_event", Integer.class));
        assertNotNull(jdbc.queryForObject("SELECT last_error FROM outbox_event", String.class));
    }

    @Test
    void dosPublicadoresSaltanFilasBloqueadasSinDuplicar() throws Exception {
        var ids = Set.of(append(queue).toString(), append(queue).toString());
        var selected = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var heldRabbit = mock(RabbitTemplate.class);
        doAnswer(
                        inv -> {
                            selected.countDown();
                            if (!release.await(10, TimeUnit.SECONDS))
                                throw new IllegalStateException("Timeout de prueba");
                            rabbit.send(
                                    inv.getArgument(0),
                                    inv.getArgument(1),
                                    inv.getArgument(2),
                                    inv.<CorrelationData>getArgument(3));
                            return null;
                        })
                .when(heldRabbit)
                .send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        try (var workers = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = workers.submit(() -> publisher(heldRabbit, 1).publishPending());
            assertTrue(selected.await(10, TimeUnit.SECONDS));
            try {
                var second = workers.submit(() -> publisher(rabbit, 1).publishPending());
                second.get(
                        10, TimeUnit.SECONDS); // Debe completar antes de liberar la primera fila.
            } finally {
                release.countDown();
            }
            first.get(15, TimeUnit.SECONDS);
        }
        assertEquals(0, store.pending());
        var received = new HashSet<String>();
        for (int i = 0; i < 2; i++) {
            var message = rabbit.receive(queue, 5000);
            assertNotNull(message);
            assertTrue(received.add(message.getMessageProperties().getMessageId()));
        }
        assertEquals(ids, received);
        assertNull(rabbit.receive(queue));
    }

    @Test
    void caidaAntesDeMarcarPublicadoRepublicaMismoEventId() {
        var id = append(queue);
        var crashingStore =
                new OutboxStore(jdbc) {
                    @Override
                    public void published(String eventId, LocalDateTime now) {
                        throw new IllegalStateException("Caída después del ACK");
                    }
                };
        new OutboxPublisher(
                        crashingStore,
                        rabbit,
                        manager,
                        clock,
                        1,
                        10000,
                        meters.counter("outbox.publish.failures"))
                .publishPending();
        assertEquals(1, store.pending());
        publisher(rabbit, 1).publishPending();
        assertEquals(0, store.pending());
        for (int i = 0; i < 2; i++) {
            var message = rabbit.receive(queue, 5000);
            assertNotNull(message);
            assertEquals(id.toString(), message.getMessageProperties().getMessageId());
        }
    }
}
