package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

/** Base temporal y contexto de persistencia: no arranca servicios, seeders ni schedulers. */
@SpringJUnitConfig(DonacionesRecientesPersistenciaTest.Config.class)
@Transactional
class DonacionesRecientesPersistenciaTest {
    @PersistenceContext EntityManager em;
    @Autowired DonacionSegmentadaRepository donaciones;

    private int documentos = 10_000;

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonacionSegmentadaRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:recientes;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
    void devuelveSoloAsignadasDeMasRecienteAMasAntiguaConTodoCargado() {
        EntidadBeneficiaria entidad = entidad("Fundación Los Pinos");
        DonacionSegmentada vieja = segmento(LocalDate.of(2026, 6, 12), entidad);
        segmento(LocalDate.of(2026, 7, 1), null);
        DonacionSegmentada nueva = segmento(LocalDate.of(2026, 7, 20), entidad);
        DonacionSegmentada medio = segmento(LocalDate.of(2026, 7, 5), entidad);
        em.flush();
        em.clear();

        var recientes = donaciones.buscarRecientes(PageRequest.of(0, 10));

        assertEquals(List.of(nueva.getId(), medio.getId(), vieja.getId()), ids(recientes));
        var util = em.getEntityManagerFactory().getPersistenceUnitUtil();
        assertTrue(
                recientes.stream()
                        .allMatch(
                                d ->
                                        util.isLoaded(d, "subCategoria")
                                                && util.isLoaded(d, "donacionOrigen")
                                                && util.isLoaded(d, "entidadAsignada")));
    }

    @Test
    void respetaElLimiteYOrdenaLosEmpatesDeFechaPorIdDesc() {
        EntidadBeneficiaria entidad = entidad("Comedor San José");
        DonacionSegmentada primera = segmento(LocalDate.of(2026, 7, 2), entidad);
        DonacionSegmentada segunda = segmento(LocalDate.of(2026, 7, 2), entidad);
        segmento(LocalDate.of(2026, 8, 1), null);
        em.flush();
        em.clear();

        assertEquals(2, donaciones.buscarRecientes(PageRequest.of(0, 2)).size());
        assertEquals(
                List.of(segunda.getId(), primera.getId()),
                ids(donaciones.buscarRecientes(PageRequest.of(0, 10))));
    }

    @Test
    void sinDonacionesAsignadasDevuelveVacio() {
        segmento(LocalDate.of(2026, 7, 2), null);
        em.flush();
        em.clear();

        assertTrue(donaciones.buscarRecientes(PageRequest.of(0, 10)).isEmpty());
    }

    @Test
    void destacadasFiltraSeleccionEstadoEntidadPeriodoYLimitaConOrdenEstable() {
        var hoy = LocalDate.of(2026, 10, 23);
        var entidad = entidad("Destino destacado");
        var limite = segmento(hoy.minusDays(29), entidad);
        limite.setEstadoActual(new Entregada());
        limite.setEsDestacada(true);
        for (var fecha : List.of(hoy.minusDays(30), hoy.plusDays(1))) {
            var d = segmento(fecha, entidad);
            d.setEstadoActual(new Entregada());
            d.setEsDestacada(true);
        }
        var sinSeleccion = segmento(hoy, entidad);
        sinSeleccion.setEstadoActual(new Entregada());
        var sinEntrega = segmento(hoy, entidad);
        sinEntrega.setEsDestacada(true);
        var sinEntidad = segmento(hoy, null);
        sinEntidad.setEstadoActual(new Entregada());
        sinEntidad.setEsDestacada(true);
        var esperadas = new java.util.ArrayList<Long>();
        for (int i = 0; i < 11; i++) {
            var d = segmento(hoy, entidad);
            d.setEstadoActual(new Entregada());
            d.setEsDestacada(true);
            esperadas.addFirst(d.getId());
        }
        em.flush();
        em.clear();
        var estado = new Entregada();
        assertEquals(
                esperadas.subList(0, 10),
                ids(
                        donaciones.buscarDestacadas(
                                hoy.minusDays(29), hoy, estado, PageRequest.of(0, 10))));
        var todas =
                donaciones.buscarDestacadas(hoy.minusDays(29), hoy, estado, PageRequest.of(0, 50));
        assertEquals(12, todas.size());
        assertEquals(limite.getId(), todas.getLast().getId());
        assertFalse(em.find(DonacionSegmentada.class, sinSeleccion.getId()).isEsDestacada());
        assertTrue(em.find(DonacionSegmentada.class, limite.getId()).isEsDestacada());
        // Database default also covers rows created without the new column by older writers.
        em.createNativeQuery("update donacion_segmentada set es_destacada = default where id = :id")
                .setParameter("id", limite.getId())
                .executeUpdate();
        em.clear();
        assertFalse(em.find(DonacionSegmentada.class, limite.getId()).isEsDestacada());
    }

    private List<Long> ids(List<DonacionSegmentada> recientes) {
        return recientes.stream().map(DonacionSegmentada::getId).toList();
    }

    private EntidadBeneficiaria entidad(String razonSocial) {
        EntidadBeneficiaria entidad =
                new EntidadBeneficiaria(
                        razonSocial, null, null, List.of(), TipoEntidadBeneficiaria.COMEDOR);
        em.persist(entidad);
        return entidad;
    }

    private DonacionSegmentada segmento(LocalDate fecha, EntidadBeneficiaria entidad) {
        DonanteHumano donante =
                new DonanteHumano(
                        List.of(
                                new MedioDeContacto(
                                        documentos + "@example.com", TipoMedio.EMAIL, true)),
                        TipoDocumento.DNI,
                        String.valueOf(documentos++),
                        "Donante",
                        "Prueba",
                        new FechaNacimiento(LocalDate.of(1990, 1, 1)),
                        Genero.MASCULINO,
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4));
        em.persist(donante);

        Categoria categoria = new Categoria("Ropa");
        em.persist(categoria);
        SubCategoria sub =
                new SubCategoria("Abrigos", categoria, TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        em.persist(sub);
        Bien bien = new Bien("Abrigos", null, null, "Prueba", null, 1.0, sub, 1.0, 1.0);
        DonacionCargada cargada = new DonacionCargada("Ropa de invierno para niños", List.of(bien));
        DonacionSegmentada segmento = new DonacionSegmentada(sub, List.of(bien), cargada, donante);
        cargada.agregarDonacionesSegmentadas(List.of(segmento));
        segmento.setEntidadAsignada(entidad);
        segmento.setFecha(fecha);
        em.persist(cargada);
        return segmento;
    }
}
