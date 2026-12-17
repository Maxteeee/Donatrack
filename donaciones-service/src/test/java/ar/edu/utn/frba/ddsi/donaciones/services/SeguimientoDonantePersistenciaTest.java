package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.donaciones.controllers.SeguimientoDonanteController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

/** Base temporal y contexto de persistencia: no arranca servicios, seeders ni schedulers. */
@SpringJUnitConfig(SeguimientoDonantePersistenciaTest.Config.class)
@Transactional
class SeguimientoDonantePersistenciaTest {
    @PersistenceContext EntityManager em;
    @Autowired DonacionSegmentadaRepository donaciones;
    @Autowired DonanteRepository donantes;

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonacionSegmentadaRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:seguimiento;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            ds.setPassword("");
            ds.setMaximumPoolSize(4);
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan("ar.edu.utn.frba.ddsi.donaciones.models.entities");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto", "create-drop"));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }

    @Test
    void filtraTrasladosPorDonanteYConservaEventosDeEntregaYFalloAlRecargar() {
        Donante propio = donante("11111111");
        Donante ajeno = donante("22222222");
        DonacionSegmentada activo = segmento(propio);
        activo.cambiarEstado(new ListaParaEntregar(), "Planificación");
        activo.cambiarEstado(new EnTraslado(), "Inicio");
        DonacionSegmentada entregado = segmento(propio);
        entregado.cambiarEstado(new ListaParaEntregar(), "Planificación");
        entregado.cambiarEstado(new EnTraslado(), "Inicio");
        entregado.cambiarEstado(new Entregada(), "Recepción");
        DonacionSegmentada fallido = segmento(propio);
        fallido.cambiarEstado(new EnTraslado(), "Inicio sin planificación en fixture");
        fallido.cambiarEstado(new EntregaFallida(), "No recibida");
        DonacionSegmentada seed = segmento(propio);
        seed.cambiarEstado(new Entregada(), "Seed sin traslado");
        segmento(ajeno).cambiarEstado(new EnTraslado(), "Ajena");
        em.flush();
        Long propioId = propio.getId();
        Long activoId = activo.getId();
        em.clear();
        var service = service();

        assertEquals(
                List.of(activoId),
                service.obtenerTraslados(propioId).stream().map(e -> e.id()).toList());
        var eventos = service.obtenerEventos(propioId, null).eventos();
        assertEquals(4, eventos.size());
        assertEquals(
                Set.of("INICIO", "ENTREGADA", "NO_ENTREGADA"),
                new HashSet<>(eventos.stream().map(e -> e.tipo()).toList()));
        assertTrue(eventos.stream().allMatch(e -> e.fecha().getOffset().equals(ZoneOffset.UTC)));
        assertFalse(eventos.stream().anyMatch(e -> "Seed sin traslado".equals(e.motivo())));
    }

    @Test
    void cursorEstablePaginaSinDuplicadosAunqueSeInserteUnEventoNuevo() {
        Donante donante = donante("33333333");
        DonacionSegmentada segmento = segmento(donante);
        LocalDateTime fecha = LocalDateTime.of(2026, 10, 10, 1, 30);
        for (int i = 0; i < 25; i++)
            segmento.getHistorial()
                    .add(
                            new CambioEstado(
                                    null, "ListaParaEntregar", "EnTraslado", fecha, "Inicio " + i));
        em.flush();
        var service = service();
        var primera = service.obtenerEventos(donante.getId(), null);
        assertEquals(20, primera.eventos().size());
        assertTrue(primera.hayMas());
        segmento.getHistorial()
                .add(
                        new CambioEstado(
                                null, "EnTraslado", "Entregada", fecha.plusHours(1), "Nuevo"));
        em.flush();
        em.clear();
        var segunda = service.obtenerEventos(donante.getId(), primera.siguienteCursor());
        assertEquals(5, segunda.eventos().size());
        assertFalse(segunda.hayMas());
        Set<Long> ids = new HashSet<>(primera.eventos().stream().map(e -> e.id()).toList());
        assertTrue(segunda.eventos().stream().allMatch(e -> ids.add(e.id())));
        assertEquals(25, ids.size());
        assertEquals(
                LocalDateTime.of(2026, 10, 9, 22, 30),
                primera.eventos()
                        .getFirst()
                        .fecha()
                        .atZoneSameInstant(java.time.ZoneId.of("America/Argentina/Buenos_Aires"))
                        .toLocalDateTime());
    }

    @Test
    void distingueDonanteSinEventosDeInexistenteYCursorInvalido() {
        Donante donante = donante("44444444");
        em.flush();
        assertTrue(service().obtenerTraslados(donante.getId()).isEmpty());
        assertTrue(service().obtenerEventos(donante.getId(), null).eventos().isEmpty());
        assertThrows(NotFoundException.class, () -> service().obtenerEventos(Long.MAX_VALUE, null));
        assertThrows(
                ValidationException.class,
                () -> service().obtenerEventos(donante.getId(), "invalido"));
    }

    private SeguimientoDonanteService service() {
        return new SeguimientoDonanteService(donaciones, donantes, "UTC");
    }

    @Test
    void endpointsSerializanElHistorialPersistidoYConservanErroresHttp() throws Exception {
        Donante donante = donante("55555555");
        DonacionSegmentada segmento = segmento(donante);
        segmento.getHistorial()
                .add(
                        new CambioEstado(
                                null,
                                "ListaParaEntregar",
                                "EnTraslado",
                                LocalDateTime.of(2026, 10, 10, 1, 30),
                                "Inicio"));
        segmento.setEstadoActual(new EnTraslado());
        em.flush();
        var mvc =
                MockMvcBuilders.standaloneSetup(new SeguimientoDonanteController(service()))
                        .setControllerAdvice(new GlobalExceptionHandler())
                        .build();
        mvc.perform(get("/donantes/{id}/seguimiento", donante.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(segmento.getId()));
        mvc.perform(get("/donantes/{id}/seguimiento/eventos", donante.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos[0].tipo").value("INICIO"))
                .andExpect(jsonPath("$.eventos[0].fecha").value("2026-10-10T01:30:00Z"));
        mvc.perform(
                        get("/donantes/{id}/seguimiento/eventos", donante.getId())
                                .param("cursor", "invalido"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/donantes/{id}/seguimiento", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void consultaEnLoteRecuperaLosDonantesDeTodosLosSegmentosSinIncluirOtros() {
        Donante a = donante("66666666");
        Donante b = donante("77777777");
        DonacionSegmentada uno = segmento(a);
        DonacionSegmentada dos = segmento(a);
        DonacionSegmentada tres = segmento(b);
        segmento(b);
        em.flush();
        var ids = Set.of(uno.getId(), dos.getId(), tres.getId());
        var donanteIds = Set.of(a.getId(), b.getId());
        em.clear();
        var recuperados = donaciones.buscarConDonantePorIds(ids);
        assertEquals(
                ids, new HashSet<>(recuperados.stream().map(DonacionSegmentada::getId).toList()));
        assertEquals(
                donanteIds,
                new HashSet<>(recuperados.stream().map(d -> d.getDonante().getId()).toList()));
        assertTrue(
                recuperados.stream()
                        .allMatch(
                                d ->
                                        em.getEntityManagerFactory()
                                                .getPersistenceUnitUtil()
                                                .isLoaded(d, "donante")));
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
