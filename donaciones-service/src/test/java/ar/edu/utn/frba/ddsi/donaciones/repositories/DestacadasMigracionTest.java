package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;

class DestacadasMigracionTest {
    @Test
    void migracionConservaFilasYAgregaMarcaFalsaObligatoria() throws Exception {
        try (var connection =
                        DriverManager.getConnection("jdbc:h2:mem:migracion_destacadas;MODE=MySQL");
                var statement = connection.createStatement()) {
            statement.execute("create table donacion_segmentada (id bigint primary key)");
            statement.execute("insert into donacion_segmentada (id) values (1)");
            statement.execute(
                    Files.readString(
                            Path.of("../scripts/migrations/20261023-donaciones-destacadas.sql")));
            try (var rows =
                    statement.executeQuery(
                            "select es_destacada from donacion_segmentada where id = 1")) {
                assertTrue(rows.next());
                assertFalse(rows.getBoolean(1));
                assertFalse(rows.wasNull());
            }
            statement.execute("insert into donacion_segmentada (id) values (2)");
            assertThrows(
                    SQLException.class,
                    () ->
                            statement.execute(
                                    "insert into donacion_segmentada (id, es_destacada) values (3, null)"));
        }
    }
}
