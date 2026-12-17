package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.outbox.*;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.messaging.NotificacionConsumer;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.*;
import com.zaxxer.hikari.HikariDataSource;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.CachingConnectionFactory;
import org.springframework.amqp.rabbit.core.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/**
 * Repite la suite de persistencia/deduplicación sobre MySQL y verifica el recorrido por RabbitMQ.
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringJUnitConfig(
        classes = NotificacionesMySqlIntegrationTest.Config.class,
        inheritLocations = false)
class NotificacionesMySqlIntegrationTest extends NotificacionesPersistenciaTest {
    @Container static final MySQLContainer MYSQL = new MySQLContainer("mysql:8.0.44");

    @Container
    static final RabbitMQContainer BROKER = new RabbitMQContainer("rabbitmq:3.13-management");

    @Configuration
    static class Config extends NotificacionesPersistenciaTest.Config {
        @Bean(destroyMethod = "close")
        @Override
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl(MYSQL.getJdbcUrl());
            ds.addDataSourceProperty("connectionTimeZone", "UTC");
            ds.setUsername(MYSQL.getUsername());
            ds.setPassword(MYSQL.getPassword());
            ds.setMaximumPoolSize(8);
            new ResourceDatabasePopulator(
                            new ClassPathResource("schema.sql"),
                            new ClassPathResource("db/outbox.sql"))
                    .execute(ds);
            return ds;
        }
    }

    @Test
    void republicacionTrasAckSinCommitLlegaDosVecesPeroGuardaYEnviaUna() {
        service.registrarContacto(
                new ar.edu.utn.frba.ddsi.notificaciones.dto.SincronizarContactoRequest(
                        TipoDestinatario.DONANTE, 801L, "Ana", TipoMedio.EMAIL, "ana@example.com"));
        var eventId = UUID.randomUUID();
        var request =
                new NotificacionRequest(
                        TipoDestinatario.DONANTE,
                        801L,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        Instant.now(),
                        eventId);
        var ds = ((org.springframework.orm.jpa.JpaTransactionManager) tx).getDataSource();
        var jdbc = new JdbcTemplate(ds);
        jdbc.update("DELETE FROM outbox_event");
        var store = new OutboxStore(jdbc);
        var converter = new JacksonJsonMessageConverter();
        var writer = new OutboxWriter(store, converter, Clock.systemUTC());
        var connection = new CachingConnectionFactory(BROKER.getHost(), BROKER.getAmqpPort());
        connection.setUsername(BROKER.getAdminUsername());
        connection.setPassword(BROKER.getAdminPassword());
        connection.setPublisherConfirmType(CachingConnectionFactory.ConfirmType.CORRELATED);
        connection.setPublisherReturns(true);
        var rabbit = new RabbitTemplate(connection);
        rabbit.setMandatory(true);
        String queue = "notificaciones.test." + eventId;
        var admin = new RabbitAdmin(connection);
        admin.declareQueue(new Queue(queue, true));
        var meters = new SimpleMeterRegistry();
        try {
            new TransactionTemplate(tx)
                    .executeWithoutResult(s -> writer.append(eventId, request, "", queue));
            var crashingStore =
                    new OutboxStore(jdbc) {
                        @Override
                        public void published(String id, LocalDateTime now) {
                            throw new IllegalStateException("Caída antes del commit");
                        }
                    };
            new OutboxPublisher(
                            crashingStore,
                            rabbit,
                            tx,
                            Clock.systemUTC(),
                            1,
                            10000,
                            meters.counter("fallas"))
                    .publishPending();
            assertEquals(1, store.pending());
            new OutboxPublisher(
                            store,
                            rabbit,
                            tx,
                            Clock.systemUTC(),
                            1,
                            10000,
                            meters.counter("fallas"))
                    .publishPending();
            assertEquals(0, store.pending());
            var consumer = new NotificacionConsumer(service, rabbit, "fallidas");
            for (int i = 0; i < 2; i++) {
                var message = rabbit.receive(queue, 5000);
                assertNotNull(message);
                assertEquals(eventId.toString(), message.getMessageProperties().getMessageId());
                message.getMessageProperties().setInferredArgumentType(NotificacionRequest.class);
                consumer.recibirNotificacion((NotificacionRequest) converter.fromMessage(message));
            }
            assertEquals(1, notificaciones.count());
            assertEquals(eventId.toString(), notificaciones.findAll().getFirst().getEventId());
            verify(sender, times(1)).notificar(any());
        } finally {
            meters.close();
            admin.deleteQueue(queue);
            connection.destroy();
        }
    }
}
