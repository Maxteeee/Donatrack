package ar.edu.utn.frba.ddsi.logisticaservice.services;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.*;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo.*;
import com.mongodb.client.MongoClients;
import dev.morphia.Morphia;
import dev.morphia.config.MorphiaConfig;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

/** Ejecutar con -Dseguimiento.mongo-test-uri apuntando a un Mongo de prueba. */
@EnabledIfSystemProperty(named = "seguimiento.mongo-test-uri", matches = ".+")
class SeguimientoMongoTest {
    @Test
    void consultaMongoFiltraSegmentosYEstadosYRetiraCamionesPorEntregaYFinalizacion() {
        String dbName = "codex_seguimiento_test_" + UUID.randomUUID().toString().replace("-", "");
        try (var client = MongoClients.create(System.getProperty("seguimiento.mongo-test-uri"))) {
            var datastore =
                    Morphia.createDatastore(
                            client,
                            MorphiaConfig.load()
                                    .database(dbName)
                                    .packages(
                                            List.of(
                                                    "ar.edu.utn.frba.ddsi.logisticaservice.models.entities"))
                                    .applyIndexes(false));
            try {
                Entrega compartida = entrega(1L, "truck-a", 10L, 99L);
                Entrega otra = entrega(2L, "truck-b", 11L);
                Entrega planificada = entrega(3L, "truck-a", 12L);
                planificada.setEstado(EstadoEntrega.PLANIFICADA);
                datastore.save(compartida);
                datastore.save(otra);
                datastore.save(planificada);
                Camion a = camion("truck-a"), b = camion("truck-b");
                datastore.save(a);
                datastore.save(b);
                datastore.save(ruta("truck-a", 1L, 3L));
                datastore.save(ruta("truck-b", 2L));
                datastore.save(
                        new Ubicacion(
                                "truck-a", -34.6, -58.4, Instant.parse("2026-10-10T01:00:00Z")));
                var entregas = new MongoEntregaRepository(datastore);
                var servicio =
                        new SeguimientoService(
                                entregas,
                                new MongoCamionRepository(datastore),
                                new MongoRutaRepository(datastore),
                                new MongoUbicacionRepository(datastore));
                assertEquals(
                        2, entregas.buscarEnTrasladoPorDonaciones(List.of(10L, 11L, 12L)).size());
                assertTrue(entregas.buscarEnTrasladoPorDonaciones(List.of(500L)).isEmpty());
                var resultado = servicio.obtener(List.of(10L, 11L));
                assertEquals(2, resultado.entregas().size());
                assertEquals(List.of(10L), resultado.entregas().getFirst().donacionIds());
                assertEquals(
                        Instant.parse("2026-10-10T01:00:00Z"),
                        resultado.entregas().getFirst().ubicacion().timestamp());
                assertNull(resultado.entregas().getLast().ubicacion());
                compartida.marcarComoEntregada();
                datastore.save(compartida);
                assertEquals(1, servicio.obtener(List.of(10L, 11L)).entregas().size());
                assertTrue(servicio.obtener(List.of(99L)).entregas().isEmpty());
                b.finalizarRutaActual();
                datastore.save(b);
                assertTrue(servicio.obtener(List.of(10L, 11L)).entregas().isEmpty());
                assertTrue(
                        new MongoUbicacionRepository(datastore)
                                .findByCamionId("truck-a")
                                .isPresent());
            } finally {
                // Solo borra la base temporal de UUID creada por esta prueba.
                client.getDatabase(dbName).drop();
            }
        }
    }

    private Camion camion(String id) {
        Camion camion = new Camion("AA123BB", 10.0, 2.0, 100.0);
        camion.setId(id);
        camion.setRutaActualId("route-" + id);
        return camion;
    }

    private Ruta ruta(String camion, Long... ids) {
        LocalDateTime inicio = LocalDateTime.of(2026, 10, 10, 1, 0);
        Ruta ruta = new Ruta("route-" + camion, inicio, inicio.plusHours(1), 1.0, 60);
        ruta.setCamionId(camion);
        for (int i = 0; i < ids.length; i++) {
            Parada p = new Parada();
            p.setEntregaId(ids[i]);
            p.setNumeroParada(i + 1);
            p.setHoraArribo(inicio.plusMinutes(i + 1));
            ruta.agregarParada(p);
        }
        return ruta;
    }

    private Entrega entrega(Long id, String camion, Long... ids) {
        Entrega entrega =
                new Entrega(
                        new EntidadBeneficiaria(1L, new Direccion(-34.6, -58.4, "Calle")),
                        Arrays.stream(ids)
                                .map(
                                        donacionId -> {
                                            Donacion d = new Donacion();
                                            d.setDonacionId(donacionId);
                                            return d;
                                        })
                                .toList());
        entrega.setId(id);
        entrega.setCamionId(camion);
        entrega.setEstado(EstadoEntrega.EN_TRASLADO);
        return entrega;
    }
}
