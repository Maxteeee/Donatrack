package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.outbox.*;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.clients.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.Notificaciones.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.persistence.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringJUnitConfig(DonacionesOutboxPersistenciaTest.Config.class)
@TestPropertySource(
        properties = {
            "app.outbox.enabled=false",
            "app.rabbitmq.exchange=notificaciones.exchange",
            "app.rabbitmq.routing-key=notificacion.donaciones"
        })
class DonacionesOutboxPersistenciaTest {
    @Configuration
    @Import({
        SeguimientoDonantePersistenciaTest.Config.class,
        OutboxConfiguration.class,
        NotificacionesOutboxAdapter.class,
        EventoDonacionMapper.class,
        NotificacionLogisticaService.class
    })
    static class Config {
        @Bean
        MeterRegistry meters() {
            return new SimpleMeterRegistry();
        }

        @Bean
        JacksonJsonMessageConverter converter() {
            return new JacksonJsonMessageConverter();
        }

        @Bean
        NotificacionesRestAdapter contactos() {
            return mock(NotificacionesRestAdapter.class);
        }

        @Bean
        DonacionSegmentadaService service(
                DonacionSegmentadaRepository d,
                EventoDonacionMapper e,
                PropuestasRepository p,
                NecesidadesRepository n,
                EntidadBeneficiariaRepository b,
                NotificacionesOutboxAdapter outbox) {
            return new DonacionSegmentadaService(
                    d,
                    e,
                    mock(CambioEstadoMapper.class),
                    mock(DonacionSegmentadaMapper.class),
                    p,
                    n,
                    b,
                    outbox,
                    mock(IncentivosPort.class),
                    mock(DonacionAsignadaMapper.class));
        }
    }

    @PersistenceContext EntityManager em;
    @Autowired DonacionSegmentadaService service;
    @Autowired NotificacionLogisticaService logistica;
    @Autowired OutboxStore store;
    @Autowired PlatformTransactionManager manager;
    @Autowired DataSource ds;
    @Autowired NotificacionesRestAdapter contactos;
    TransactionTemplate tx;
    Long donacionId;
    Long entidadId;
    Long necesidadId;

    @BeforeEach
    void fixture() {
        tx = new TransactionTemplate(manager);
        new JdbcTemplate(ds).update("DELETE FROM outbox_event");
        tx.executeWithoutResult(
                s -> {
                    var d = segmento(donante(UUID.randomUUID().toString()));
                    em.flush();
                    donacionId = d.getId();
                    var necesidad =
                            new Necesidad(
                                    TipoNecesidad.EXTRAORDINARIA,
                                    null,
                                    "Prueba",
                                    d.getSubCategoria(),
                                    10,
                                    LocalDate.now());
                    em.persist(necesidad);
                    var entidad =
                            new EntidadBeneficiaria(
                                    "Comedor", null, null, null, TipoEntidadBeneficiaria.COMEDOR);
                    entidad.registrarNecesidad(necesidad);
                    em.persist(entidad);
                    entidadId = entidad.getId();
                    necesidadId = necesidad.getId();
                    var propuesta = new PropuestaMatchmaking();
                    ReflectionTestUtils.setField(propuesta, "donacionSegmentada", d);
                    propuesta.setEstado(EstadoPropuesta.VALIDA);
                    em.persist(propuesta);
                });
    }

    ActualizarEstadoDonacionRequestDTO asignar() {
        return new ActualizarEstadoDonacionRequestDTO(
                TipoTransicionDonacion.ASIGNAR, "Asignación", necesidadId, entidadId);
    }

    String estado() {
        return tx.execute(
                s -> em.find(DonacionSegmentada.class, donacionId).getEstadoActual().nombre());
    }

    @Test
    void asignacionIndividualConfirmaEstadoYDosEventosSinHttp() {
        service.aplicarEvento(donacionId, asignar());
        assertEquals("Asignada", estado());
        assertEquals(2, store.pending());
        var json =
                new JdbcTemplate(ds).queryForList("SELECT payload FROM outbox_event", String.class);
        assertTrue(json.stream().allMatch(p -> p.contains("eventId") && p.contains("ASIGNADA")));
        verifyNoInteractions(contactos);
    }

    @Test
    void fallaPosteriorRevierteAsignacionYEventosEnLaMismaConexionJpa() {
        assertThrows(
                IllegalStateException.class,
                () ->
                        tx.executeWithoutResult(
                                s -> {
                                    service.aplicarEvento(donacionId, asignar());
                                    assertEquals(2, store.pending());
                                    throw new IllegalStateException("Falla posterior");
                                }));
        assertEquals("Deposito", estado());
        assertEquals(0, store.pending());
        assertEquals(
                EstadoPropuesta.VALIDA,
                tx.execute(
                        s ->
                                em.createQuery(
                                                "select p.estado from PropuestaMatchmaking p where p.donacionSegmentada.id = :id",
                                                EstadoPropuesta.class)
                                        .setParameter("id", donacionId)
                                        .getSingleResult()));
    }

    @Test
    void loteConSegundoIdInexistenteReviertePrimerCambioYSusAvisos() {
        assertThrows(
                RuntimeException.class,
                () ->
                        service.aplicarEventoEnMasa(
                                new ActualizarEstadosDonacionesEnMasaRequestDTO(
                                        List.of(donacionId, Long.MAX_VALUE),
                                        TipoTransicionDonacion.ASIGNAR,
                                        "Asignación",
                                        necesidadId,
                                        entidadId)));
        assertEquals("Deposito", estado());
        assertEquals(0, store.pending());
    }

    @Test
    void loteValidoConfirmaEventosYLogisticaTambienEsTransaccionDeEscritura() {
        service.aplicarEventoEnMasa(
                new ActualizarEstadosDonacionesEnMasaRequestDTO(
                        List.of(donacionId),
                        TipoTransicionDonacion.ASIGNAR,
                        "Asignación",
                        necesidadId,
                        entidadId));
        assertEquals("Asignada", estado());
        assertEquals(2, store.pending());
        logistica.notificarEntrega(
                new NotificacionEntregaRequestDTO(
                        List.of(donacionId),
                        entidadId,
                        TipoNotificacion.EN_CAMINO,
                        "En camino",
                        "Mensaje",
                        Instant.now()));
        assertEquals(4, store.pending());
    }

    @Test
    void permiteUltimoExcedenteYRechazaOtraAsignacionSinCrearAvisos() {
        tx.executeWithoutResult(
                s -> {
                    em.find(Necesidad.class, necesidadId).getEtapaActual().setCantidadObjetivo(5);
                    em.find(DonacionSegmentada.class, donacionId)
                            .getBienes()
                            .getFirst()
                            .setCantidad(4.0);
                });
        Long segunda = nuevaDonacion(5);
        Long tercera = nuevaDonacion(1);
        service.aplicarEvento(donacionId, asignar());
        service.aplicarEvento(segunda, asignar());
        assertThrows(BusinessRuleException.class, () -> service.aplicarEvento(tercera, asignar()));
        tx.executeWithoutResult(
                s -> {
                    var etapa = em.find(Necesidad.class, necesidadId).getEtapaActual();
                    assertEquals(9, etapa.getCantidadComprometida());
                    assertEquals(0, etapa.getCantidadRecibida());
                    assertEquals(
                            "Deposito",
                            em.find(DonacionSegmentada.class, tercera).getEstadoActual().nombre());
                    assertEquals(
                            EstadoPropuesta.VALIDA,
                            em.createQuery(
                                            "select p.estado from PropuestaMatchmaking p where p.donacionSegmentada.id = :id",
                                            EstadoPropuesta.class)
                                    .setParameter("id", tercera)
                                    .getSingleResult());
                });
        assertEquals(4, store.pending());
    }

    @Test
    void dosAsignacionesSimultaneasNoSuperanUnObjetivoYaComprometido() throws Exception {
        tx.executeWithoutResult(
                s -> {
                    em.find(Necesidad.class, necesidadId).getEtapaActual().setCantidadObjetivo(5);
                    em.find(DonacionSegmentada.class, donacionId)
                            .getBienes()
                            .getFirst()
                            .setCantidad(5.0);
                });
        Long segunda = nuevaDonacion(5);
        CountDownLatch listas = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> resultados = new ArrayList<>();
            for (Long id : List.of(donacionId, segunda)) {
                resultados.add(
                        pool.submit(
                                () -> {
                                    listas.countDown();
                                    assertTrue(inicio.await(10, TimeUnit.SECONDS));
                                    try {
                                        service.aplicarEvento(id, asignar());
                                        return true;
                                    } catch (BusinessRuleException ex) {
                                        return false;
                                    }
                                }));
            }
            assertTrue(listas.await(10, TimeUnit.SECONDS));
            inicio.countDown();
            int exitosas = 0;
            for (Future<Boolean> resultado : resultados) {
                if (resultado.get(15, TimeUnit.SECONDS)) exitosas++;
            }
            assertEquals(1, exitosas);
            assertEquals(
                    5.0,
                    tx.execute(
                            s ->
                                    em.find(Necesidad.class, necesidadId)
                                            .getEtapaActual()
                                            .getCantidadComprometida()));
            assertEquals(2, store.pending());
        } finally {
            inicio.countDown();
            pool.shutdownNow();
        }
    }

    private Long nuevaDonacion(double cantidad) {
        return tx.execute(
                s -> {
                    DonacionSegmentada primera = em.find(DonacionSegmentada.class, donacionId);
                    Bien bien =
                            new Bien(
                                    "Jabón",
                                    null,
                                    null,
                                    "Prueba",
                                    null,
                                    cantidad,
                                    primera.getSubCategoria(),
                                    1.0,
                                    1.0);
                    DonacionCargada origen = new DonacionCargada("Prueba", List.of(bien));
                    DonacionSegmentada nueva =
                            new DonacionSegmentada(
                                    primera.getSubCategoria(),
                                    List.of(bien),
                                    origen,
                                    primera.getDonante());
                    origen.agregarDonacionesSegmentadas(List.of(nueva));
                    em.persist(origen);
                    var propuesta = new PropuestaMatchmaking();
                    ReflectionTestUtils.setField(propuesta, "donacionSegmentada", nueva);
                    propuesta.setEstado(EstadoPropuesta.VALIDA);
                    em.persist(propuesta);
                    return nueva.getId();
                });
    }

    private Donante donante(String documento) {
        var donante =
                new DonanteHumano(
                        List.of(
                                new MedioDeContacto(
                                        documento + "@example.com", TipoMedio.EMAIL, true)),
                        TipoDocumento.DNI,
                        documento,
                        "Donante",
                        "Prueba",
                        new FechaNacimiento(LocalDate.of(1990, 1, 1)),
                        Genero.MASCULINO,
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4));
        em.persist(donante);
        return donante;
    }

    private DonacionSegmentada segmento(Donante donante) {
        Categoria categoria = new Categoria("Higiene");
        em.persist(categoria);
        SubCategoria sub =
                new SubCategoria("Jabón", categoria, TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        em.persist(sub);
        Bien bien = new Bien("Jabón", null, null, "Prueba", null, 1.0, sub, 1.0, 1.0);
        DonacionCargada cargada = new DonacionCargada("Prueba", List.of(bien));
        DonacionSegmentada segmento = new DonacionSegmentada(sub, List.of(bien), cargada, donante);
        cargada.agregarDonacionesSegmentadas(List.of(segmento));
        em.persist(cargada);
        return segmento;
    }
}
