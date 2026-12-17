package ar.edu.utn.frba.ddsi.notificaciones;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.notificaciones.dto.*;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.*;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.*;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.EnvioExternoService;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesConsultaService;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesLecturaService;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import ar.edu.utn.frba.ddsi.notificaciones.services.RegistroNotificacionService;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.*;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import java.time.Instant;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.*;
import org.springframework.transaction.support.TransactionTemplate;

/** Esquema SQL real sobre H2 en modo MySQL; no activa Async, Rabbit, seeders ni proveedores. */
@SpringJUnitConfig(NotificacionesPersistenciaTest.Config.class)
class NotificacionesPersistenciaTest {
    @PersistenceContext EntityManager em;
    @Autowired NotificadorService service;
    @Autowired RegistroNotificacionService registro;
    @Autowired Validator validator;
    @Autowired PlatformTransactionManager tx;
    @Autowired NotificacionesConsultaService consultas;
    @Autowired NotificacionesLecturaService lectura;
    @Autowired ContactoRepository contactos;
    @Autowired NotificacionRepository notificaciones;
    @Autowired MedioContactoRepository medios;
    @Autowired Notificador sender;
    private final Instant fecha = Instant.parse("2026-10-10T01:30:00.123456Z");

    @Test
    void eventoRepetidoConservaUnaNotificacionYNoRepiteEnvio() {
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 701L, "d@example.com"));
        var eventId = UUID.randomUUID();
        var request =
                new NotificacionRequest(
                        TipoDestinatario.DONANTE,
                        701L,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        fecha,
                        eventId);
        service.procesarEnvio(request);
        service.procesarEnvio(request);
        assertEquals(1, notificaciones.count());
        assertEquals(eventId.toString(), notificaciones.findAll().getFirst().getEventId());
        verify(sender, times(1)).notificar(any());
        assertEquals(1, medios.count());
    }

    @Test
    void eventosDistintosConContenidoIdenticoNoSeDeduplican() {
        for (int i = 0; i < 2; i++) {
            service.procesarEnvio(
                    new NotificacionRequest(
                            TipoDestinatario.DONANTE,
                            701L,
                            TipoNotificacion.ASIGNADA,
                            "Asignada",
                            "Mensaje",
                            fecha,
                            UUID.randomUUID()));
        }
        assertEquals(2, notificaciones.count());
    }

    @Test
    void consumidoresConcurrentesRegistranUnaVezYConfirmanLosDuplicados() throws Exception {
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 701L, "d@example.com"));
        var request =
                new NotificacionRequest(
                        TipoDestinatario.DONANTE,
                        701L,
                        TipoNotificacion.ASIGNADA,
                        "Asignada",
                        "Mensaje",
                        fecha,
                        UUID.randomUUID());
        var start = new java.util.concurrent.CountDownLatch(1);
        try (var pool = java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = new java.util.ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 0; i < 4; i++) {
                tasks.add(
                        pool.submit(
                                () -> {
                                    start.await();
                                    service.procesarEnvio(request);
                                    return null;
                                }));
            }
            start.countDown();
            for (var task : tasks) task.get(20, java.util.concurrent.TimeUnit.SECONDS);
        }
        assertEquals(1, notificaciones.count());
        verify(sender, times(1)).notificar(any());
    }

    @Configuration
    @EnableJpaRepositories(basePackageClasses = ContactoRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:notificaciones;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            ds.setPassword("");
            ds.setMaximumPoolSize(4);
            new ResourceDatabasePopulator(new ClassPathResource("schema.sql")).execute(ds);
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan("ar.edu.utn.frba.ddsi.notificaciones.models.entities");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(
                    Map.of("hibernate.hbm2ddl.auto", "none", "hibernate.jdbc.time_zone", "UTC"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }

        @Bean(destroyMethod = "close")
        ValidatorFactory validatorFactory() {
            return Validation.buildDefaultValidatorFactory();
        }

        @Bean
        Validator validator(ValidatorFactory factory) {
            return factory.getValidator();
        }

        @Bean
        Notificador sender() {
            return mock(Notificador.class);
        }

        @Bean
        RegistroNotificacionService registro(NotificacionRepository n, Validator v) {
            return new RegistroNotificacionService(n, v);
        }

        @Bean
        EnvioExternoService envio(
                ContactoRepository c,
                MedioContactoRepository m,
                NotificacionRepository n,
                Notificador sender) {
            return new EnvioExternoService(c, m, n, sender);
        }

        @Bean
        NotificadorService service(
                ContactoRepository c,
                RegistroNotificacionService registro,
                EnvioExternoService envio,
                Validator validator) {
            return new NotificadorService(c, registro, envio, validator);
        }

        @Bean
        NotificacionesConsultaService consultas(NotificacionRepository n) {
            return new NotificacionesConsultaService(n);
        }

        @Bean
        NotificacionesLecturaService lectura(NotificacionRepository n) {
            return new NotificacionesLecturaService(n);
        }
    }

    @BeforeEach
    void limpiar() {
        notificaciones.deleteAll();
        medios.deleteAll();
        contactos.deleteAll();
        reset(sender);
    }

    @Test
    void separaDestinatariosDelMismoNumeroYConservaHistorialAlActualizarContacto() {
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 501L, "anterior@example.com"));
        service.registrarContacto(
                contacto(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L, "entidad@example.com"));
        var donante = service.obtenerPorDestinatario(TipoDestinatario.DONANTE, 501L);
        var entidad = service.obtenerPorDestinatario(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L);
        assertNotEquals(501L, donante.getUserID());
        assertNotEquals(donante.getUserID(), entidad.getUserID());
        Long idInterno = donante.getUserID();

        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 501L));
        service.procesarEnvio(aviso(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L));
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 501L, "nuevo@example.com"));
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 501L, "nuevo@example.com"));

        assertEquals(2, contactos.count());
        assertEquals(
                idInterno,
                service.obtenerPorDestinatario(TipoDestinatario.DONANTE, 501L).getUserID());
        assertEquals(
                "nuevo@example.com",
                service.obtenerPorDestinatario(TipoDestinatario.DONANTE, 501L).getContacto());
        assertEquals(
                "entidad@example.com",
                service.obtenerPorDestinatario(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L)
                        .getContacto());
        var historial =
                notificaciones.findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
                        TipoDestinatario.DONANTE, 501L);
        assertEquals(1, historial.size());
        var guardado = historial.getFirst();
        assertEquals(TipoNotificacion.ASIGNADA, guardado.getTipo());
        assertEquals("Donación asignada", guardado.getTitulo());
        assertEquals("Mensaje real", guardado.getMensaje());
        assertEquals(fecha, guardado.getFechaEmision());
        assertFalse(guardado.getLeida());
        assertEquals(
                "anterior@example.com",
                new TransactionTemplate(tx)
                        .execute(
                                status ->
                                        notificaciones
                                                .findById(guardado.getId())
                                                .orElseThrow()
                                                .getMedio()
                                                .getValor()));
    }

    @Test
    void restriccionSqlImpideDuplicarLaIdentidadExterna() {
        contactos.saveAndFlush(
                new Contacto(
                        TipoDestinatario.DONANTE, 77L, "Ana", TipoMedio.EMAIL, "a@example.com"));
        assertThrows(
                DataIntegrityViolationException.class,
                () ->
                        contactos.saveAndFlush(
                                new Contacto(
                                        TipoDestinatario.DONANTE,
                                        77L,
                                        "Otra",
                                        TipoMedio.EMAIL,
                                        "b@example.com")));
    }

    @Test
    void sinContactoDelTipoExactoGuardaAvisoSinIntentarEnvio() {
        service.registrarContacto(
                contacto(TipoDestinatario.ENTIDAD_BENEFICIARIA, 90L, "e@example.com"));
        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 90L));
        assertEquals(1, notificaciones.count());
        assertEquals(0, medios.count());
        var aviso = notificaciones.findAll().getFirst();
        assertNull(aviso.getContacto());
        assertNull(aviso.getMedio());
        assertFalse(aviso.getEnviada());
        assertFalse(aviso.getLeida());
        assertEquals(1, consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 90L).size());
        verifyNoInteractions(sender);
    }

    @Test
    void registrarContactoNoEnviaAvisosPreviosPeroPermiteElSiguiente() {
        service.procesarEnvio(aviso(TipoDestinatario.ENTIDAD_BENEFICIARIA, 90L));
        service.registrarContacto(
                contacto(TipoDestinatario.ENTIDAD_BENEFICIARIA, 90L, "e@example.com"));
        verifyNoInteractions(sender);
        assertNull(notificaciones.findAll().getFirst().getMedio());
        service.procesarEnvio(aviso(TipoDestinatario.ENTIDAD_BENEFICIARIA, 90L));
        verify(sender, times(1)).notificar(any());
        assertEquals(2, notificaciones.count());
        assertEquals(1, medios.count());
    }

    @Test
    void avisoSobreviveAFallaDeResolucionDeContactoYRollbackDelInvocador() {
        var envio = mock(EnvioExternoService.class);
        doThrow(new IllegalStateException("No se pudo consultar contactos"))
                .when(envio)
                .intentar(anyLong());
        var coordinador = new NotificadorService(contactos, registro, envio, validator);
        new TransactionTemplate(tx)
                .executeWithoutResult(
                        status -> {
                            coordinador.procesarEnvio(aviso(TipoDestinatario.DONANTE, 88L));
                            status.setRollbackOnly();
                        });
        assertEquals(1, notificaciones.count());
        assertEquals(1, consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 88L).size());
        verifyNoInteractions(sender);
    }

    @Test
    void httpYRabbitGuardanSinContactoSinInvocarProveedoresNiColaDeFallos() throws Exception {
        var mvc =
                org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(
                                new ar.edu.utn.frba.ddsi.notificaciones.controllers
                                        .NotificadorController(service))
                        .build();
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
                                        "/notificaciones")
                                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"destinatarioTipo\":\"ENTIDAD_BENEFICIARIA\",\"destinatarioId\":88,\"tipo\":\"ASIGNADA\",\"titulo\":\"Aviso\",\"mensaje\":\"Mensaje\",\"fechaEmision\":\"2026-10-24T18:00:00Z\"}"))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isOk());
        var rabbit = mock(org.springframework.amqp.rabbit.core.RabbitTemplate.class);
        new ar.edu.utn.frba.ddsi.notificaciones.messaging.NotificacionConsumer(
                        service, rabbit, "fallidas")
                .recibirNotificacion(aviso(TipoDestinatario.DONANTE, 88L));
        assertEquals(2, notificaciones.count());
        verifyNoInteractions(sender, rabbit);
        lectura.marcarTodasComoLeidas(TipoDestinatario.ENTIDAD_BENEFICIARIA, 88L);
        assertTrue(
                consultas
                        .obtenerPorDestinatario(TipoDestinatario.ENTIDAD_BENEFICIARIA, 88L)
                        .getFirst()
                        .leida());
        assertFalse(
                consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 88L).getFirst().leida());
    }

    @Test
    void envioExitosoMarcaSoloElEnvioExternoYRechazoConservaBandeja() {
        service.registrarContacto(contacto(TipoDestinatario.DONANTE, 70L, "d@example.com"));
        doAnswer(
                        inv -> {
                            inv.<Notificacion>getArgument(0).marcarComoEnviada();
                            return null;
                        })
                .when(sender)
                .notificar(any());
        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 70L));
        assertTrue(notificaciones.findAll().getFirst().getEnviada());
        assertFalse(notificaciones.findAll().getFirst().getLeida());
        reset(sender); // Proveedor sin confirmación: no marca enviada.
        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 70L));
        assertEquals(1, notificaciones.findAll().stream().filter(n -> !n.getEnviada()).count());
        assertEquals(2, consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 70L).size());
    }

    @Test
    void falloDelProveedorConservaLaNotificacionEnLaBandeja() {
        service.registrarContacto(
                contacto(TipoDestinatario.DONANTE, 601L, "donante601@example.com"));
        doThrow(new IllegalStateException("Proveedor caído"))
                .when(sender)
                .notificar(any(Notificacion.class));
        clearInvocations(sender);

        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 601L));

        var guardadas = notificaciones.findAll();
        assertEquals(1, guardadas.size());
        assertFalse(guardadas.getFirst().getEnviada());
        assertEquals("Mensaje real", guardadas.getFirst().getMensaje());
        verify(sender).notificar(any(Notificacion.class));
    }

    @Test
    void rechazaMensajesAnterioresSinIdentidadOMetadatosAntesDeEnviar() {
        clearInvocations(sender);
        assertThrows(
                ValidationException.class,
                () ->
                        service.procesarEnvio(
                                new NotificacionRequest(
                                        null, 1L, null, null, "Mensaje viejo", null)));
        assertThrows(
                ValidationException.class,
                () ->
                        service.procesarEnvio(
                                new NotificacionRequest(
                                        TipoDestinatario.DONANTE,
                                        1L,
                                        TipoNotificacion.ASIGNADA,
                                        "Título",
                                        " ",
                                        fecha)));
        assertEquals(0, notificaciones.count());
        assertEquals(0, medios.count());
        verifyNoInteractions(sender);
    }

    @Test
    void consultaYMarcadoAislanTipoEIdExternoEnLaBase() {
        service.registrarContacto(
                contacto(TipoDestinatario.DONANTE, 501L, "donante501@example.com"));
        service.registrarContacto(
                contacto(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L, "entidad501@example.com"));
        service.registrarContacto(
                contacto(TipoDestinatario.DONANTE, 502L, "donante502@example.com"));
        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 501L));
        service.procesarEnvio(
                new NotificacionRequest(
                        TipoDestinatario.DONANTE,
                        501L,
                        TipoNotificacion.EN_CAMINO,
                        "En camino",
                        "Segundo aviso",
                        fecha.plusSeconds(1)));
        service.procesarEnvio(aviso(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L));
        service.procesarEnvio(aviso(TipoDestinatario.DONANTE, 502L));

        var propios = consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 501L);
        assertEquals(2, propios.size());
        assertEquals(TipoNotificacion.EN_CAMINO, propios.get(0).tipo());
        assertEquals(TipoNotificacion.ASIGNADA, propios.get(1).tipo());
        assertTrue(propios.stream().noneMatch(NotificacionResponse::leida));
        assertTrue(consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 999L).isEmpty());

        lectura.marcarTodasComoLeidas(TipoDestinatario.DONANTE, 501L);
        lectura.marcarTodasComoLeidas(TipoDestinatario.DONANTE, 501L);

        assertTrue(
                consultas.obtenerPorDestinatario(TipoDestinatario.DONANTE, 501L).stream()
                        .allMatch(NotificacionResponse::leida));
        assertFalse(
                consultas
                        .obtenerPorDestinatario(TipoDestinatario.ENTIDAD_BENEFICIARIA, 501L)
                        .getFirst()
                        .leida());
        assertFalse(
                consultas
                        .obtenerPorDestinatario(TipoDestinatario.DONANTE, 502L)
                        .getFirst()
                        .leida());
    }

    private SincronizarContactoRequest contacto(TipoDestinatario tipo, Long id, String email) {
        return new SincronizarContactoRequest(tipo, id, "Participante", TipoMedio.EMAIL, email);
    }

    private NotificacionRequest aviso(TipoDestinatario tipo, Long id) {
        return new NotificacionRequest(
                tipo, id, TipoNotificacion.ASIGNADA, "Donación asignada", "Mensaje real", fecha);
    }
}
