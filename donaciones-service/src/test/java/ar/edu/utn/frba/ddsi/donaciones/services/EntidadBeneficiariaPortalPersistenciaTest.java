package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionEntidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

/**
 * Base temporal y contexto de persistencia: valida las consultas del portal contra el esquema real.
 */
@SpringJUnitConfig(EntidadBeneficiariaPortalPersistenciaTest.Config.class)
@Transactional
class EntidadBeneficiariaPortalPersistenciaTest {
    @PersistenceContext EntityManager em;
    @Autowired DonacionEntidadRepository donaciones;
    @Autowired EntidadBeneficiariaRepository entidades;

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonacionEntidadRepository.class)
    @EnableTransactionManagement
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:portal-entidad;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
    void listaSoloLasDonacionesAsignadasALaEntidadConSusDatosYUltimaAsignacion() {
        EntidadBeneficiaria propia = entidad("Comedor Sur");
        EntidadBeneficiaria ajena = entidad("Escuela Norte");
        Donante donante = donante("11111111");
        DonacionSegmentada asignada = segmento(donante, propia);
        asignada.getHistorial()
                .add(
                        new CambioEstado(
                                null,
                                "Deposito",
                                "Asignada",
                                LocalDateTime.of(2026, 9, 1, 10, 0),
                                "Asignación"));
        asignada.setEstadoActual(new Asignada());
        DonacionSegmentada enCamino = segmento(donante, propia);
        enCamino.setEstadoActual(new EnTraslado());
        segmento(donante, ajena);
        segmento(donante, null);
        em.flush();
        Long entidadId = propia.getId();
        Set<Long> esperadas = Set.of(asignada.getId(), enCamino.getId());
        em.clear();

        var respuesta = service().listarDonaciones(entidadId);

        assertEquals(esperadas, new HashSet<>(respuesta.stream().map(d -> d.id()).toList()));
        var detalle =
                respuesta.stream()
                        .filter(d -> d.id().equals(asignada.getId()))
                        .findFirst()
                        .orElseThrow();
        assertEquals("Asignada", detalle.estado());
        assertEquals("Higiene", detalle.categoria());
        assertEquals("Jabón", detalle.subcategoria());
        assertEquals("Donante Prueba", detalle.donante());
        assertEquals(4.0, detalle.cantidad());
        assertEquals(UnidadMedida.UNIDADES, detalle.unidad());
        assertEquals(LocalDateTime.of(2026, 9, 1, 10, 0), detalle.fechaAsignacion());
    }

    @Test
    void seguimientoFiltraPorEntidadYConservaSoloTransicionesDeTraslado() {
        EntidadBeneficiaria propia = entidad("Comedor Sur");
        EntidadBeneficiaria ajena = entidad("Escuela Norte");
        Donante donante = donante("22222222");
        DonacionSegmentada activo = segmento(donante, propia);
        activo.cambiarEstado(new ListaParaEntregar(), "Planificación");
        activo.cambiarEstado(new EnTraslado(), "Inicio");
        DonacionSegmentada entregado = segmento(donante, propia);
        entregado.cambiarEstado(new ListaParaEntregar(), "Planificación");
        entregado.cambiarEstado(new EnTraslado(), "Inicio");
        entregado.cambiarEstado(new Entregada(), "Recepción");
        DonacionSegmentada deOtra = segmento(donante, ajena);
        deOtra.cambiarEstado(new ListaParaEntregar(), "Planificación");
        deOtra.cambiarEstado(new EnTraslado(), "Ajena");
        em.flush();
        Long entidadId = propia.getId();
        Long activoId = activo.getId();
        em.clear();

        assertEquals(
                List.of(activoId),
                service().obtenerTraslados(entidadId).stream().map(s -> s.id()).toList());
        var eventos = service().obtenerEventos(entidadId, null).eventos();
        assertEquals(3, eventos.size());
        assertEquals(
                Set.of("INICIO", "ENTREGADA"),
                new HashSet<>(eventos.stream().map(e -> e.tipo()).toList()));
        assertFalse(eventos.stream().anyMatch(e -> "Ajena".equals(e.motivo())));
    }

    @Test
    void necesidadesSeLeenDesdeLaEntidadPersistida() {
        EntidadBeneficiaria entidad = entidad("Comedor Sur");
        Categoria categoria = new Categoria("Alimentos");
        em.persist(categoria);
        SubCategoria arroz =
                new SubCategoria("Arroz", categoria, TipoBien.SIMPLE, UnidadMedida.KILOGRAMOS);
        em.persist(arroz);
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.RECURRENTE,
                        new Periodo(TipoPeriodo.MES, 1),
                        "Arroz para el comedor",
                        arroz,
                        50,
                        LocalDate.of(2026, 9, 1));
        em.persist(necesidad);
        entidad.registrarNecesidad(necesidad);
        em.flush();
        Long entidadId = entidad.getId();
        em.clear();

        var respuesta = service().listarNecesidades(entidadId);

        assertEquals(1, respuesta.size());
        assertEquals("Alimentos", respuesta.getFirst().categoria());
        assertEquals(TipoNecesidad.RECURRENTE, respuesta.getFirst().tipo());
        assertEquals(TipoPeriodo.MES, respuesta.getFirst().periodoTipo());
        assertEquals(0, respuesta.getFirst().cantidadRecibida());
        assertFalse(respuesta.getFirst().satisfecha());
    }

    @Test
    void coberturaPersistidaSoloSumaRecepcionesConfirmadasInclusoConExcedente() {
        EntidadBeneficiaria entidad = entidad("Comedor Sur");
        Donante donante = donante("33333333");
        DonacionSegmentada entregada = segmento(donante, entidad);
        entregada.setEstadoActual(new Entregada());
        Bien bien =
                new Bien(
                        "Jabón",
                        null,
                        null,
                        "Prueba",
                        null,
                        4.0,
                        entregada.getSubCategoria(),
                        1.0,
                        1.0);
        DonacionCargada origen = new DonacionCargada("Prueba", List.of(bien));
        DonacionSegmentada pendiente =
                new DonacionSegmentada(entregada.getSubCategoria(), List.of(bien), origen, donante);
        pendiente.setEntidadAsignada(entidad);
        pendiente.setEstadoActual(new EnTraslado());
        origen.agregarDonacionesSegmentadas(List.of(pendiente));
        em.persist(origen);
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Jabón para el comedor",
                        entregada.getSubCategoria(),
                        5,
                        LocalDate.now());
        necesidad.nuevaDonacion(entregada);
        necesidad.nuevaDonacion(pendiente);
        em.persist(necesidad);
        entidad.registrarNecesidad(necesidad);
        em.flush();
        Long entidadId = entidad.getId();
        Long pendienteId = pendiente.getId();
        em.clear();

        var parcial = service().listarNecesidades(entidadId).getFirst();
        assertEquals(4, parcial.cantidadRecibida());
        assertEquals(8, parcial.cantidadAsignada());
        assertEquals(5, parcial.cantidadObjetivoEtapa());
        assertNotNull(parcial.fechaInicioEtapa());
        assertNull(parcial.fechaFinEtapa());
        assertFalse(parcial.satisfecha());

        em.find(DonacionSegmentada.class, pendienteId)
                .aplicarEvento(
                        new EventoDonacion(
                                null, TipoTransicionDonacion.ENTREGAR, "Recepción confirmada"));
        em.flush();
        em.clear();

        var completa = service().listarNecesidades(entidadId).getFirst();
        assertEquals(8, completa.cantidadRecibida());
        assertTrue(completa.satisfecha());
    }

    @Test
    void nuevaEtapaPersistidaEmpiezaVaciaYConservaExcedenteEnLaAnterior() {
        EntidadBeneficiaria entidad = entidad("Comedor Sur");
        DonacionSegmentada segmento = segmento(donante("44444444"), entidad);
        segmento.setEstadoActual(new Entregada());
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.RECURRENTE,
                        new Periodo(TipoPeriodo.SEMANA, 1),
                        "Jabón semanal",
                        segmento.getSubCategoria(),
                        3,
                        LocalDate.now().minusWeeks(1));
        necesidad.nuevaDonacion(segmento);
        em.persist(necesidad);
        entidad.registrarNecesidad(necesidad);
        em.flush();
        Long id = necesidad.getId();
        em.clear();
        Necesidad cargada = em.find(Necesidad.class, id);
        assertFalse(cargada.admiteNuevasAsignaciones());
        cargada.crearNuevaEtapa();
        em.flush();
        em.clear();
        Necesidad renovada = em.find(Necesidad.class, id);
        assertEquals(2, renovada.getEtapas().size());
        assertEquals(4, renovada.getEtapas().getFirst().getCantidadComprometida());
        assertEquals(4, renovada.getEtapas().getFirst().getCantidadRecibida());
        assertEquals(0, renovada.getEtapaActual().getCantidadComprometida());
        assertEquals(0, renovada.getEtapaActual().getCantidadRecibida());
        assertEquals(3, renovada.getEtapaActual().getCantidadObjetivo());
        assertTrue(renovada.admiteNuevasAsignaciones());
        var respuesta = service().listarNecesidades(entidad.getId()).getFirst();
        assertEquals(0, respuesta.cantidadAsignada());
        assertEquals(3, respuesta.cantidadObjetivoEtapa());
        assertEquals(renovada.getEtapaActual().getFechaInicio(), respuesta.fechaInicioEtapa());
        assertEquals(renovada.getEtapaActual().getFechaFin(), respuesta.fechaFinEtapa());
    }

    private EntidadBeneficiariaPortalService service() {
        return new EntidadBeneficiariaPortalService(entidades, donaciones, "UTC");
    }

    private EntidadBeneficiaria entidad(String razonSocial) {
        var entidad =
                new EntidadBeneficiaria(
                        razonSocial,
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4),
                        new MedioDeContacto("1144445555", TipoMedio.TELEFONO, true),
                        List.of(),
                        TipoEntidadBeneficiaria.COMEDOR);
        em.persist(entidad);
        return entidad;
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

    private DonacionSegmentada segmento(Donante donante, EntidadBeneficiaria destino) {
        Categoria categoria = new Categoria("Higiene");
        em.persist(categoria);
        SubCategoria sub =
                new SubCategoria("Jabón", categoria, TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        em.persist(sub);
        Bien bien = new Bien("Jabón", null, null, "Prueba", null, 4.0, sub, 1.0, 1.0);
        DonacionCargada cargada = new DonacionCargada("Prueba", List.of(bien));
        DonacionSegmentada segmento = new DonacionSegmentada(sub, List.of(bien), cargada, donante);
        segmento.setEntidadAsignada(destino);
        cargada.agregarDonacionesSegmentadas(List.of(segmento));
        em.persist(cargada);
        return segmento;
    }
}
