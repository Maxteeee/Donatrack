package ar.edu.utn.frba.ddsi.common.outbox;

import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

/** Usa la conexión vinculada a la transacción JPA del productor. Fechas en UTC. */
public class OutboxStore {
    private final JdbcTemplate jdbc;

    public OutboxStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record Event(
            String id, String payload, String exchange, String routingKey, int attempts) {}

    public void insert(
            String id, String payload, String exchange, String routingKey, LocalDateTime now) {
        jdbc.update(
                """
                INSERT INTO outbox_event
                (event_id, payload, exchange_name, routing_key, created_at, next_attempt_at)
                VALUES (?, ?, ?, ?, ?, ?)
                """,
                id,
                payload,
                exchange,
                routingKey,
                now,
                now);
    }

    /** Debe ejecutarse dentro de la transacción que publica y actualiza este evento. */
    public Optional<Event> lockNext(LocalDateTime now) {
        return jdbc
                .query(
                        """
                SELECT event_id, payload, exchange_name, routing_key, attempts
                FROM outbox_event
                WHERE published_at IS NULL AND next_attempt_at <= ?
                ORDER BY next_attempt_at, created_at, event_id
                LIMIT 1 FOR UPDATE SKIP LOCKED
                """,
                        (rs, row) ->
                                new Event(
                                        rs.getString(1),
                                        rs.getString(2),
                                        rs.getString(3),
                                        rs.getString(4),
                                        rs.getInt(5)),
                        now)
                .stream()
                .findFirst();
    }

    public void published(String id, LocalDateTime now) {
        jdbc.update(
                """
                UPDATE outbox_event SET published_at = ?, attempts = attempts + 1, last_error = NULL
                WHERE event_id = ?
                """,
                now,
                id);
    }

    public void failed(String id, LocalDateTime next, String error) {
        jdbc.update(
                """
                UPDATE outbox_event SET attempts = attempts + 1, next_attempt_at = ?, last_error = ?
                WHERE event_id = ?
                """,
                next,
                error,
                id);
    }

    public long pending() {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM outbox_event WHERE published_at IS NULL", Long.class);
    }

    public Optional<LocalDateTime> oldestPending() {
        return Optional.ofNullable(
                jdbc.queryForObject(
                        "SELECT MIN(created_at) FROM outbox_event WHERE published_at IS NULL",
                        LocalDateTime.class));
    }
}
