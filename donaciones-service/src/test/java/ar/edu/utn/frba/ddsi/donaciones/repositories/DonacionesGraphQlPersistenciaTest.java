package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verifyNoInteractions;

import ar.edu.utn.frba.ddsi.donaciones.config.GraphQlCostosConfig;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonacionesGraphQlController;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.ConsultaDonacionesDepositoPersistenciaTest.SqlCapturado;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService;
import com.zaxxer.hikari.HikariDataSource;
import graphql.execution.instrumentation.Instrumentation;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.graphql.data.method.annotation.support.AnnotatedControllerConfigurer;
import org.springframework.graphql.execution.*;
import org.springframework.graphql.support.DefaultExecutionGraphQlRequest;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringJUnitConfig(DonacionesGraphQlPersistenciaTest.Config.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class DonacionesGraphQlPersistenciaTest {
    private static final int CANTIDAD = 50;
    private static final LocalDate FECHA = LocalDate.of(2026, 11, 20);
    @PersistenceContext private EntityManager em;
    @Autowired private JpaTransactionManager transacciones;
    @Autowired private DefaultExecutionGraphQlService graphql;
    @Autowired private SqlCapturado sql;
    @MockitoSpyBean private DonacionesGraphQlController resolver;
    @MockitoSpyBean private ConsultaDonacionesDepositoService consulta;
    @MockitoSpyBean private DonacionSegmentadaRepository repositorio;
    private final List<Long> ids = new ArrayList<>();
    private Long entidadId;

    @BeforeAll
    void prepararDatosEnTransaccionSeparada() {
        new TransactionTemplate(transacciones)
                .executeWithoutResult(
                        status -> {
                            var categoria = new Categoria("Alimentos");
                            em.persist(categoria);
                            var subcategoria =
                                    new SubCategoria(
                                            "Arroz",
                                            categoria,
                                            TipoBien.SIMPLE,
                                            UnidadMedida.KILOGRAMOS);
                            em.persist(subcategoria);
                            var entidad =
                                    new EntidadBeneficiaria(
                                            "Comedor",
                                            null,
                                            null,
                                            List.of(),
                                            TipoEntidadBeneficiaria.COMEDOR);
                            em.persist(entidad);
                            entidadId = entidad.getId();
                            for (int i = 0; i < CANTIDAD; i++) {
                                var direccion =
                                        new Direccion(
                                                null,
                                                "Calle",
                                                "" + (i + 1),
                                                "Ciudad",
                                                "Provincia",
                                                -34.6,
                                                -58.4);
                                Donante donante;
                                if (i % 2 == 0) {
                                    donante =
                                            new DonanteHumano(
                                                    contacto(i),
                                                    TipoDocumento.DNI,
                                                    "dni" + i,
                                                    "Persona" + i,
                                                    "Apellido",
                                                    null,
                                                    null,
                                                    direccion);
                                } else {
                                    var juridico =
                                            new DonanteJuridico(
                                                    contacto(i),
                                                    TipoDocumento.CUIT,
                                                    "cuit" + i,
                                                    "Organización" + i,
                                                    new Rubro("Social"),
                                                    TipoJuridico.ONG,
                                                    List.of(new Representante(contacto(i + 20))));
                                    juridico.setDireccion(direccion);
                                    donante = juridico;
                                }
                                em.persist(donante);
                                var bienes = new ArrayList<Bien>();
                                var bien =
                                        new Bien(
                                                "Arroz",
                                                null,
                                                null,
                                                "Prueba",
                                                null,
                                                1.25,
                                                subcategoria,
                                                1.0,
                                                1.0);
                                bien.setFechaVencimiento(FECHA.plusDays(10));
                                bienes.add(bien);
                                var segundo =
                                        new Bien(
                                                "Arroz",
                                                null,
                                                null,
                                                "Prueba",
                                                null,
                                                2.5,
                                                subcategoria,
                                                1.0,
                                                1.0);
                                segundo.setFechaVencimiento(FECHA.plusDays(15));
                                bienes.add(segundo);
                                var origen = new DonacionCargada("Prueba", bienes);
                                var segmento =
                                        new DonacionSegmentada(
                                                subcategoria, bienes, origen, donante);
                                segmento.setFecha(FECHA);
                                if (i < 3) segmento.setEntidadAsignada(entidad);
                                if (i == 1) segundo.setFechaVencimiento(null);
                                if (i == 3) segundo.setCantidad(null);
                                if (i == 4)
                                    bienes.forEach(
                                            b -> {
                                                b.setFechaVencimiento(null);
                                                b.setCantidad(null);
                                            });
                                if (i == 5) segmento.setBienes(List.of());
                                origen.agregarDonacionesSegmentadas(List.of(segmento));
                                em.persist(origen);
                                ids.add(segmento.getId());
                            }
                            em.flush();
                            em.clear();
                        });
    }

    private static List<MedioDeContacto> contacto(int i) {
        return List.of(new MedioDeContacto("prueba" + i + "@example.com", TipoMedio.EMAIL, true));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 6, 50})
    void seleccionCondicionalMantieneUnaDosOTresConsultas(int limite) {
        for (String extra :
                List.of(
                        "",
                        "datosBienes { cantidad fechaVencimiento }",
                        "nombreDonante",
                        "nombreDonante datosBienes { cantidad fechaVencimiento }")) {
            int esperado =
                    1
                            + (extra.contains("datosBienes") ? 1 : 0)
                            + (extra.contains("nombreDonante") ? 1 : 0);
            var pagina = ejecutar("limite: " + limite, extra, esperado);
            var items = items(pagina);
            assertThat(items).hasSize(limite);
            for (int i = 0; i < limite; i++) {
                assertThat(items.get(i).get("id")).isEqualTo(ids.get(i).toString());
                if (extra.contains("nombreDonante")) {
                    assertThat(items.get(i).get("nombreDonante"))
                            .isEqualTo(
                                    i % 2 == 0 ? "Persona" + i + " Apellido" : "Organización" + i);
                }
            }
            assertThat(pagina.get("haySiguiente")).isEqualTo(limite < CANTIDAD);
            assertThat(pagina.get("siguienteCursor"))
                    .isEqualTo(limite < CANTIDAD ? ids.get(limite - 1).toString() : null);
        }
    }

    @Test
    void conservaNullMinimoYEscalaresSinCargarEntidadesAdicionales() {
        var pagina =
                ejecutar("limite: 6", "datosBienes { cantidad fechaVencimiento } nombreDonante", 3);
        var items = items(pagina);
        assertThat(datos(items.get(0)))
                .containsEntry("cantidad", 3.75)
                .containsEntry("fechaVencimiento", "2026-11-30");
        assertThat(datos(items.get(3)))
                .containsEntry("cantidad", null)
                .containsEntry("fechaVencimiento", "2026-11-30");
        assertThat(datos(items.get(4)))
                .containsEntry("cantidad", null)
                .containsEntry("fechaVencimiento", null);
        assertThat(datos(items.get(5)))
                .containsEntry("cantidad", null)
                .containsEntry("fechaVencimiento", null);
        assertThat(items.get(0))
                .containsEntry("unidadMedida", "KILOGRAMOS")
                .containsEntry("fechaRegistro", "2026-11-20")
                .containsEntry("destacada", false);
        assertThat(((Map<?, ?>) items.get(0).get("entidadAsignada")).get("razonSocial"))
                .isEqualTo("Comedor");
        assertThat(items.get(5)).containsEntry("entidadAsignada", null);
    }

    @Test
    void filtrosYCursorSoloEnriquecenLasFilasVisibles() {
        String filtro =
                "filtro: {estado: DEPOSITO, entidadAsignadaId: \""
                        + entidadId
                        + "\", registradaDesde: \"2026-11-20\", registradaHasta: \"2026-11-20\", fechaVencimiento: \"2026-11-30\"}, limite: 2";
        var pagina = ejecutar(filtro, "datosBienes { cantidad } nombreDonante", 3);
        assertThat(items(pagina))
                .extracting(f -> f.get("id"))
                .containsExactly(ids.get(0).toString(), ids.get(1).toString());
        var ultima =
                ejecutar(
                        filtro + ", despuesDe: \"" + pagina.get("siguienteCursor") + "\"",
                        "datosBienes { cantidad } nombreDonante",
                        3);
        assertThat(items(ultima))
                .extracting(f -> f.get("id"))
                .containsExactly(ids.get(2).toString());
        assertThat(ultima.get("haySiguiente")).isEqualTo(false);
        assertThat(ultima.get("siguienteCursor")).isNull();
        var vacia =
                ejecutar(
                        "despuesDe: \"9223372036854775807\"",
                        "datosBienes { cantidad } nombreDonante",
                        1);
        assertThat(items(vacia)).isEmpty();
    }

    @Test
    void operacionExcedidaNoEjecutaResolversServiciosRepositorioNiSql() {
        clearInvocations(resolver, consulta, repositorio);
        sql.limpiar();
        String documento =
                "{"
                        + java.util.stream.IntStream.range(0, 6)
                                .mapToObj(i -> "a" + i + ":donacionesParaGestion(limite:50){...F}")
                                .collect(java.util.stream.Collectors.joining(" "))
                        + "} fragment F on PaginaDonacionesGestion {items{id}}";
        var respuesta =
                graphql.execute(
                                new DefaultExecutionGraphQlRequest(
                                        documento,
                                        null,
                                        Map.of(),
                                        Map.of(),
                                        UUID.randomUUID().toString(),
                                        Locale.ROOT))
                        .block(Duration.ofSeconds(15));
        assertThat(respuesta).isNotNull();
        assertThat(respuesta.getErrors()).hasSize(1);
        assertThat(respuesta.getErrors().getFirst().getErrorType().toString())
                .isEqualTo("ExecutionAborted");
        verifyNoInteractions(resolver, consulta, repositorio);
        assertThat(sql.capturadas()).isEmpty();
        LoggerFactory.getLogger(getClass())
                .info("Operación excedida: resolvers=0 servicios=0 repositorio=0 SQL=0");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> ejecutar(String argumentos, String extra, int esperadas) {
        // No hay transacción exterior: cada servicio abre y cierra un EntityManager propio.
        assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
        sql.limpiar();
        String documento =
                "{ donacionesParaGestion("
                        + argumentos
                        + ") { items { id estado articulo unidadMedida fechaRegistro destacada entidadAsignada { id razonSocial } "
                        + extra
                        + " } haySiguiente siguienteCursor } }";
        var respuesta =
                graphql.execute(
                                new DefaultExecutionGraphQlRequest(
                                        documento,
                                        null,
                                        Map.of(),
                                        Map.of(),
                                        UUID.randomUUID().toString(),
                                        Locale.ROOT))
                        .block(Duration.ofSeconds(15));
        assertThat(respuesta).isNotNull();
        assertThat(respuesta.getErrors()).isEmpty();
        var sentencias = sql.capturadas();
        LoggerFactory.getLogger(getClass())
                .info(
                        "SQL integrado limite/filtro={} campos={} esperado={} obtenido={} sentencias={}",
                        argumentos,
                        extra,
                        esperadas,
                        sentencias.size(),
                        sentencias);
        assertThat(sentencias)
                .hasSize(esperadas)
                .allSatisfy(s -> assertThat(s).startsWith("select "));
        var pagina =
                (Map<String, Object>)
                        ((Map<String, Object>) respuesta.getData()).get("donacionesParaGestion");
        for (String lote : sentencias.subList(1, sentencias.size())) {
            // Los únicos parámetros de estos lotes son los IDs visibles, sin la fila adicional.
            assertThat(lote.chars().filter(c -> c == '?').count()).isEqualTo(items(pagina).size());
        }
        return pagina;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> items(Map<String, Object> pagina) {
        return (List<Map<String, Object>>) pagina.get("items");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> datos(Map<String, Object> item) {
        return (Map<String, Object>) item.get("datosBienes");
    }

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonacionSegmentadaRepository.class)
    @EnableTransactionManagement
    @Import({
        ConsultaDonacionesDepositoService.class,
        DonacionesGraphQlController.class,
        GraphQlCostosConfig.class
    })
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() throws SQLException {
            if (Boolean.getBoolean("deposito.mysql"))
                return new ConsultaDonacionesDepositoPersistenciaTest.MysqlTemporal();
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:graphql_deposito;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            return ds;
        }

        @Bean
        SqlCapturado sqlCapturado() {
            return new SqlCapturado();
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(
                DataSource ds, SqlCapturado sql) {
            return new ConsultaDonacionesDepositoPersistenciaTest.Config()
                    .entityManagerFactory(ds, sql);
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }

        @Bean
        BatchLoaderRegistry batchLoaderRegistry() {
            return new DefaultBatchLoaderRegistry();
        }

        @Bean
        AnnotatedControllerConfigurer annotatedControllerConfigurer() {
            return new AnnotatedControllerConfigurer();
        }

        @Bean
        GraphQlSource graphQlSource(
                AnnotatedControllerConfigurer configurer, List<Instrumentation> instrumentaciones) {
            return GraphQlSource.schemaResourceBuilder()
                    .schemaResources(new ClassPathResource("graphql/deposito.graphqls"))
                    .configureRuntimeWiring(configurer)
                    .instrumentation(instrumentaciones)
                    .build();
        }

        @Bean
        DefaultExecutionGraphQlService executionGraphQlService(
                GraphQlSource source, BatchLoaderRegistry registry) {
            var service = new DefaultExecutionGraphQlService(source);
            service.addDataLoaderRegistrar(registry);
            return service;
        }
    }
}
