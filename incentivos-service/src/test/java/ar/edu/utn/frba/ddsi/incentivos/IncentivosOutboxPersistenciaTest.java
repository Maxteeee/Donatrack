package ar.edu.utn.frba.ddsi.incentivos;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.outbox.*;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Bien.BienMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Notificacion.NotificacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.clients.NotificacionesOutboxAdapter;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringJUnitConfig(IncentivosOutboxPersistenciaTest.Config.class)
@TestPropertySource(
        properties = {
            "app.outbox.enabled=false",
            "app.rabbitmq.exchange=notificaciones.exchange",
            "app.rabbitmq.routing-key=notificacion.incentivos"
        })
class IncentivosOutboxPersistenciaTest {
    @Configuration
    @Import({
        PerfilesLoteServicePersistenciaTest.Config.class,
        OutboxConfiguration.class,
        NotificacionesOutboxAdapter.class,
        NotificacionMapper.class,
        DonacionMapper.class,
        BienMapper.class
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
        DifusorDeHitosService difusor() {
            return mock(DifusorDeHitosService.class);
        }

        @Bean
        PerfilService service(
                PerfilRepository repo,
                CategoriaService categorias,
                DonacionMapper mapper,
                NotificacionesOutboxAdapter outbox,
                DifusorDeHitosService difusor) {
            return new PerfilService(
                    repo,
                    categorias,
                    mock(ProgresoMisionMapper.class),
                    mock(PerfilMapper.class),
                    mapper,
                    outbox,
                    difusor);
        }
    }

    @PersistenceContext EntityManager em;
    @Autowired PerfilService service;
    @Autowired PerfilRepository perfiles;
    @Autowired OutboxStore store;
    @Autowired PlatformTransactionManager manager;
    @Autowired DataSource ds;
    @Autowired DifusorDeHitosService difusor;
    Long donanteId;
    TransactionTemplate tx;

    @BeforeEach
    void fixture() {
        reset(difusor);
        tx = new TransactionTemplate(manager);
        new JdbcTemplate(ds).update("DELETE FROM outbox_event");
        donanteId = Math.abs(UUID.randomUUID().getMostSignificantBits());
        tx.executeWithoutResult(
                s -> {
                    var siguiente =
                            new Categoria(
                                    "Plata",
                                    null,
                                    new ArrayList<>(
                                            List.of(
                                                    new Mision(
                                                            "Siguiente",
                                                            "Otra",
                                                            2,
                                                            new Insignia("otra.svg", "Otra"),
                                                            new DonacionesExitosas(2)))));
                    var primera =
                            new Categoria(
                                    "Bronce",
                                    siguiente,
                                    new ArrayList<>(
                                            List.of(
                                                    new Mision(
                                                            "Primera",
                                                            "Una entrega",
                                                            1,
                                                            new Insignia(
                                                                    "primera.svg", "Primer logro"),
                                                            new DonacionesExitosas(1)))));
                    em.persist(primera);
                    em.persist(new Perfil(donanteId, primera, "Ana"));
                });
        service.registrar(
                donanteId,
                new RegistrarDonacionRequestDTO(99L, LocalDate.now(), List.of(), donanteId));
    }

    @Test
    void confirmarPersisteProgresoCategoriaYAmbosEventosEnLaMismaTransaccion() {
        service.confirmar(donanteId, new ConfirmarDonacionRequestDTO(99L, LocalDate.now(), 20L));
        assertEquals(2, store.pending());
        tx.executeWithoutResult(
                s -> {
                    var perfil = perfiles.findByDonanteId(donanteId).orElseThrow();
                    assertEquals("Plata", perfil.getCategoria().getNombre());
                    assertEquals(1, perfil.getTotalDonacionesExitosas());
                    assertEquals(1, perfil.getMisionesCompletadas().size());
                });
        service.confirmar(donanteId, new ConfirmarDonacionRequestDTO(99L, LocalDate.now(), 20L));
        assertEquals(2, store.pending());
    }

    @Test
    void falloPosteriorAlPrimerAvisoRevierteProgresoYOutbox() {
        doThrow(new IllegalStateException("Fallo posterior al evento"))
                .when(difusor)
                .notificarHitoAlcanzado(any());
        assertThrows(
                IllegalStateException.class,
                () ->
                        service.confirmar(
                                donanteId,
                                new ConfirmarDonacionRequestDTO(99L, LocalDate.now(), 20L)));
        assertEquals(0, store.pending());
        tx.executeWithoutResult(
                s -> {
                    var perfil = perfiles.findByDonanteId(donanteId).orElseThrow();
                    assertEquals("Bronce", perfil.getCategoria().getNombre());
                    assertEquals(0, perfil.getTotalDonacionesExitosas());
                    assertTrue(perfil.getMisionesCompletadas().isEmpty());
                });
    }
}
