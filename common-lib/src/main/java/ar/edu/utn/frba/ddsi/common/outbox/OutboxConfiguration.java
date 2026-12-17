package ar.edu.utn.frba.ddsi.common.outbox;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import javax.sql.DataSource;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.PlatformTransactionManager;

/** Importada explícitamente solo por productores, sin escanear entidades de otros servicios. */
@Configuration
public class OutboxConfiguration {
    @Bean
    public OutboxStore outboxStore(DataSource dataSource, MeterRegistry registry) {
        new ResourceDatabasePopulator(new ClassPathResource("db/outbox.sql")).execute(dataSource);
        var store = new OutboxStore(new JdbcTemplate(dataSource));
        Gauge.builder("outbox.pending", store, OutboxStore::pending).register(registry);
        Gauge.builder(
                        "outbox.oldest.pending.age.seconds",
                        store,
                        OutboxConfiguration::oldestPendingAge)
                .register(registry);
        return store;
    }

    private static double oldestPendingAge(OutboxStore store) {
        var now = LocalDateTime.now(Clock.systemUTC());
        return store.oldestPending()
                .map(created -> (double) Math.max(0, ChronoUnit.SECONDS.between(created, now)))
                .orElse(0d);
    }

    @Bean
    public OutboxWriter outboxWriter(OutboxStore store, JacksonJsonMessageConverter converter) {
        return new OutboxWriter(store, converter, Clock.systemUTC());
    }

    @Bean
    @ConditionalOnProperty(name = "app.outbox.enabled", havingValue = "true", matchIfMissing = true)
    public OutboxPublisher outboxPublisher(
            OutboxStore store,
            RabbitTemplate rabbit,
            PlatformTransactionManager manager,
            MeterRegistry registry,
            @Value("${app.outbox.batch-size:50}") int batchSize,
            @Value("${app.outbox.confirm-timeout-ms:10000}") long timeout) {
        return new OutboxPublisher(
                store,
                rabbit,
                manager,
                Clock.systemUTC(),
                batchSize,
                timeout,
                Counter.builder("outbox.publish.failures").register(registry));
    }
}
