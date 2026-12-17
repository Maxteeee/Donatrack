package ar.edu.utn.frba.ddsi.donaciones.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.EntidadAsignada;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Pagina;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.PersistenceContext;
import java.nio.charset.StandardCharsets;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.hibernate.Session;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;

@SpringJUnitConfig(ConsultaDonacionesDepositoPersistenciaTest.Config.class)
@Transactional
class ConsultaDonacionesDepositoPersistenciaTest {
    private static final LocalDate REGISTRO = LocalDate.of(2026, 11, 20);
    private static final LocalDate VENCIMIENTO = LocalDate.of(2026, 12, 15);

    @PersistenceContext EntityManager em;
    @Autowired ConsultaDonacionesDepositoService consulta;
    @Autowired SqlCapturado sql;
    private SubCategoria subcategoria;
    private DonanteHumano donante;

    @BeforeEach
    void crearCatalogoYDonante() {
        var categoria = new Categoria("Alimentos");
        em.persist(categoria);
        subcategoria =
                new SubCategoria("Arroz", categoria, TipoBien.SIMPLE, UnidadMedida.KILOGRAMOS);
        em.persist(subcategoria);
        donante =
                new DonanteHumano(
                        List.of(new MedioDeContacto("deposito@example.com", TipoMedio.EMAIL, true)),
                        TipoDocumento.DNI,
                        "40123456",
                        "Donante",
                        "Prueba",
                        new FechaNacimiento(LocalDate.of(1990, 1, 1)),
                        Genero.MASCULINO,
                        new Direccion(null, "Calle", "123", "Buenos Aires", "CABA", -34.6, -58.4));
        em.persist(donante);
    }

    @Test
    void convierteLosSieteEstadosAlPersistirProyectarYFiltrar() {
        List<EstadoDonacion> estados =
                List.of(
                        new Deposito(),
                        new Asignada(),
                        new ListaParaEntregar(),
                        new EnTraslado(),
                        new Entregada(),
                        new EntregaFallida(),
                        new Vencida());
        var segmentos = estados.stream().map(estado -> segmento(estado, null)).toList();
        var codigos =
                List.of(
                        "DEPOSITO",
                        "ASIGNADA",
                        "LISTA_PARA_ENTREGAR",
                        "EN_TRASLADO",
                        "ENTREGADA",
                        "ENTREGA_FALLIDA",
                        "VENCIDA");
        recargar();

        assertThat(
                        em.createNativeQuery(
                                        "select estado from donacion_segmentada order by id",
                                        String.class)
                                .getResultList())
                .isEqualTo(codigos);
        assertThat(consultar(null, null, 50, null).items())
                .extracting(Donacion::estado)
                .containsExactlyElementsOf(codigos);
        for (int i = 0; i < estados.size(); i++) {
            Pagina pagina = consultar(estados.get(i), null, 1, null);
            assertThat(pagina.items())
                    .singleElement()
                    .satisfies(fila -> assertThat(fila.entidadAsignada()).isNull());
            assertThat(ids(pagina)).containsExactly(segmentos.get(i).getId());
        }

        var jpql =
                em.createQuery(
                        "select d.id from DonacionSegmentada d where d.estadoActual in :estados order by d.id",
                        Long.class);
        assertThat(jpql.setParameter("estados", estados).getResultList())
                .containsExactlyElementsOf(
                        segmentos.stream().map(DonacionSegmentada::getId).toList());
        assertThat(jpql.setParameter("estados", List.of(new ListaParaEntregar())).getResultList())
                .containsExactly(segmentos.get(2).getId());
    }

    @Test
    void aplicaEstadoYVencimientoExactoAntesDelLimite() {
        segmento(new Deposito(), null, VENCIMIENTO.minusDays(1), VENCIMIENTO);
        var primera = segmento(new Deposito(), null, VENCIMIENTO, null);
        segmento(new Asignada(), null, VENCIMIENTO);
        segmento(new Deposito(), null, null, null);
        var segunda = segmento(new Deposito(), null, VENCIMIENTO, VENCIMIENTO);
        var sinBienes = segmento(new Deposito(), null, VENCIMIENTO);
        sinBienes.setBienes(List.of());
        var tercera = segmento(new Deposito(), null, VENCIMIENTO, VENCIMIENTO.plusDays(1));
        recargar();

        Pagina pagina = consultar(new Deposito(), VENCIMIENTO, 2, null);
        assertThat(ids(pagina)).containsExactly(primera.getId(), segunda.getId());
        assertThat(pagina.haySiguiente()).isTrue();
        assertThat(pagina.siguienteCursor()).isEqualTo(segunda.getId());

        Pagina finalPagina = consultar(new Deposito(), VENCIMIENTO, 2, pagina.siguienteCursor());
        assertThat(ids(finalPagina)).containsExactly(tercera.getId());
        assertThat(finalPagina.haySiguiente()).isFalse();
        assertThat(finalPagina.siguienteCursor()).isNull();
        assertThat(ids(consultar(null, null, 50, null))).contains(sinBienes.getId());
        assertThat(consultar(null, VENCIMIENTO.plusDays(1), 2, null))
                .isEqualTo(new Pagina(List.of(), false, null));
    }

    @Test
    void omiteCodigosHistoricosAntesDePaginar() {
        var codigosHistoricos = List.of("DESCONOCIDO", "deposito", "DÉPOSITO", "DEPOSITO ");
        var idsHistoricos =
                codigosHistoricos.stream()
                        .map(codigo -> segmento(new Deposito(), null).getId())
                        .toList();
        var primera = segmento(new Deposito(), null);
        var segunda = segmento(new Deposito(), null);
        recargar();
        for (int i = 0; i < idsHistoricos.size(); i++) {
            em.createNativeQuery("update donacion_segmentada set estado = :codigo where id = :id")
                    .setParameter("codigo", codigosHistoricos.get(i))
                    .setParameter("id", idsHistoricos.get(i))
                    .executeUpdate();
        }
        assertThat(
                        em.createNativeQuery(
                                        "select estado from donacion_segmentada where id < :id order by id",
                                        String.class)
                                .setParameter("id", primera.getId())
                                .getResultList())
                .containsExactlyElementsOf(codigosHistoricos);

        for (EstadoDonacion filtro : new EstadoDonacion[] {null, new Deposito()}) {
            Pagina pagina = consultar(filtro, null, 1, null);
            assertThat(ids(pagina)).containsExactly(primera.getId());
            assertThat(pagina.haySiguiente()).isTrue();
            assertThat(pagina.siguienteCursor()).isEqualTo(primera.getId());
            Pagina ultima = consultar(filtro, null, 1, pagina.siguienteCursor());
            assertThat(ids(ultima)).containsExactly(segunda.getId());
            assertThat(ultima.haySiguiente()).isFalse();
            assertThat(ultima.siguienteCursor()).isNull();
        }
    }

    @Test
    void traeLaProyeccionCompletaEnUnaSolaLecturaLimitada() {
        var entidad =
                new EntidadBeneficiaria(
                        "Comedor Sur", null, null, List.of(), TipoEntidadBeneficiaria.COMEDOR);
        em.persist(entidad);
        var destacada = segmento(new Entregada(), entidad, VENCIMIENTO);
        destacada.setEsDestacada(true);
        var sinEntidad = segmento(new Entregada(), null, VENCIMIENTO);
        recargar();

        Pagina pagina = consultar(new Entregada(), VENCIMIENTO, 2, null);
        assertThat(pagina)
                .isEqualTo(
                        new Pagina(
                                List.of(
                                        new Donacion(
                                                destacada.getId(),
                                                "ENTREGADA",
                                                REGISTRO,
                                                true,
                                                "Arroz",
                                                UnidadMedida.KILOGRAMOS,
                                                new EntidadAsignada(
                                                        entidad.getId(), "Comedor Sur")),
                                        new Donacion(
                                                sinEntidad.getId(),
                                                "ENTREGADA",
                                                REGISTRO,
                                                false,
                                                "Arroz",
                                                UnidadMedida.KILOGRAMOS,
                                                null)),
                                false,
                                null));
        assertThat(sql.sentencias)
                .singleElement()
                .satisfies(
                        sentencia -> {
                            assertThat(sentencia)
                                    .startsWith("select ")
                                    .contains(
                                            "min(",
                                            "fecha_vencimiento",
                                            "donacion_segmentada_id",
                                            "order by");
                            assertThat(sentencia).containsAnyOf("limit ?", "fetch first ?");
                            assertThat(sentencia)
                                    .doesNotContain("count(", "donante", "donacion_cargada");
                        });
        if (Boolean.getBoolean("deposito.mysql")) {
            verificarEsquemaYPlanesMysql(sql.sentencias.getFirst());
        }
    }

    private void verificarEsquemaYPlanesMysql(String consultaSql) {
        var log = LoggerFactory.getLogger(ConsultaDonacionesDepositoPersistenciaTest.class);
        em.unwrap(Session.class)
                .doWork(
                        conexion -> {
                            try (var sentencia = conexion.createStatement();
                                    var ddl =
                                            sentencia.executeQuery(
                                                    "show create table donacion_segmentada")) {
                                assertThat(ddl.next()).isTrue();
                                assertThat(ddl.getString(2))
                                        .contains(
                                                "`id` bigint NOT NULL AUTO_INCREMENT",
                                                "utf8mb4_0900_ai_ci");
                                log.info(
                                        "MySQL {} usa BIGINT AUTO_INCREMENT y utf8mb4_0900_ai_ci",
                                        conexion.getMetaData().getDatabaseProductVersion());
                            }
                            log.info("SQL de la página de depósito en MySQL: {}", consultaSql);
                            try (var explain =
                                    conexion.prepareStatement("explain " + consultaSql)) {
                                explain.setLong(1, 0L);
                                explain.setBytes(
                                        2, "ENTREGADA".getBytes(StandardCharsets.US_ASCII));
                                explain.setNull(3, Types.BIGINT);
                                explain.setNull(4, Types.BIGINT);
                                for (int parametro = 5; parametro <= 8; parametro++) {
                                    explain.setNull(parametro, Types.DATE);
                                }
                                explain.setInt(11, 3);
                                for (LocalDate fecha : new LocalDate[] {VENCIMIENTO, null}) {
                                    explain.setObject(9, fecha, Types.DATE);
                                    explain.setObject(10, fecha, Types.DATE);
                                    try (var plan = explain.executeQuery()) {
                                        assertThat(plan.next()).isTrue();
                                        do {
                                            log.info(
                                                    "EXPLAIN vencimiento={} tabla={} tipo={} índice={}",
                                                    fecha,
                                                    plan.getString("table"),
                                                    plan.getString("type"),
                                                    plan.getString("key"));
                                        } while (plan.next());
                                    }
                                }
                            }
                        });
    }

    @Test
    void aceptaElIdComoUmbralAunqueNoHayaFilaEnEsePunto() {
        var primero = segmento(new Deposito(), null);
        var borrado = segmento(new Deposito(), null);
        var ultimo = segmento(new Deposito(), null);
        em.remove(borrado);
        recargar();

        assertThat(primero.getId()).isLessThan(borrado.getId());
        assertThat(borrado.getId()).isLessThan(ultimo.getId());
        assertThat(ids(consultar(null, null, 50, borrado.getId()))).containsExactly(ultimo.getId());
        assertThat(consultar(null, null, 50, Long.MAX_VALUE))
                .isEqualTo(new Pagina(List.of(), false, null));
    }

    @Test
    void rechazaLimiteYCursorInvalidosAntesDelSql() {
        sql.sentencias.clear();
        assertThatThrownBy(() -> consultar(null, null, 0, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("límite");
        assertThatThrownBy(() -> consultar(null, null, 51, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("límite");
        assertThatThrownBy(() -> consultar(null, null, 1, 0L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cursor");
        assertThatThrownBy(() -> consultar(null, null, 1, -1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cursor");
        assertThat(sql.sentencias).isEmpty();
    }

    @Test
    void filtraEntidadYRangoInclusivoConExtremosIndependientes() {
        var entidad = entidad("Comedor elegido");
        var otra = entidad("Otro comedor");
        var anterior = segmento(new Deposito(), entidad);
        anterior.setFecha(REGISTRO.minusDays(1));
        var borde = segmento(new Deposito(), entidad);
        var posterior = segmento(new Deposito(), otra);
        posterior.setFecha(REGISTRO.plusDays(1));
        var sinEntidad = segmento(new Deposito(), null);
        recargar();

        assertThat(ids(filtrar(null, entidad.getId(), null, null, null, 50, null)))
                .containsExactly(anterior.getId(), borde.getId());
        assertThat(filtrar(null, Long.MAX_VALUE, null, null, null, 50, null))
                .isEqualTo(new Pagina(List.of(), false, null));
        assertThat(ids(filtrar(null, null, REGISTRO, null, null, 50, null)))
                .containsExactly(borde.getId(), posterior.getId(), sinEntidad.getId());
        assertThat(ids(filtrar(null, null, null, REGISTRO, null, 50, null)))
                .containsExactly(anterior.getId(), borde.getId(), sinEntidad.getId());
        assertThat(ids(filtrar(null, null, REGISTRO, REGISTRO, null, 50, null)))
                .containsExactly(borde.getId(), sinEntidad.getId());
        assertThat(
                        ids(
                                filtrar(
                                        null,
                                        entidad.getId(),
                                        REGISTRO.minusDays(1),
                                        REGISTRO,
                                        null,
                                        50,
                                        null)))
                .containsExactly(anterior.getId(), borde.getId());
        assertThat(consulta.consultar(null, 50, null))
                .isEqualTo(
                        consulta.consultar(
                                new ConsultaDonacionesDepositoService.Filtro(
                                        null, null, null, null, null),
                                50,
                                null));
    }

    @Test
    void combinaLosCincoFiltrosAntesDePaginarConDescartesIntercalados() {
        var entidad = entidad("Comedor elegido");
        var otra = entidad("Otro comedor");
        segmento(new Deposito(), otra, VENCIMIENTO);
        var primera = segmento(new Deposito(), entidad, VENCIMIENTO, VENCIMIENTO.plusDays(5));
        primera.setFecha(REGISTRO.minusDays(1));
        segmento(new Asignada(), entidad, VENCIMIENTO);
        var fueraDeRango = segmento(new Deposito(), entidad, VENCIMIENTO);
        fueraDeRango.setFecha(REGISTRO.plusDays(1));
        segmento(new Deposito(), entidad, VENCIMIENTO.minusDays(1), VENCIMIENTO);
        var historica = segmento(new Deposito(), entidad, VENCIMIENTO);
        var segunda = segmento(new Deposito(), entidad, null, VENCIMIENTO);
        segmento(new Deposito(), null, VENCIMIENTO);
        segmento(new Deposito(), entidad, null, null);
        var sinBienes = segmento(new Deposito(), entidad);
        sinBienes.setBienes(List.of());
        var tercera = segmento(new Deposito(), entidad, VENCIMIENTO);
        var anterior = segmento(new Deposito(), entidad, VENCIMIENTO);
        anterior.setFecha(REGISTRO.minusDays(2));
        recargar();
        em.createNativeQuery("update donacion_segmentada set estado = 'DÉPOSITO' where id = :id")
                .setParameter("id", historica.getId())
                .executeUpdate();
        sql.sentencias.clear();

        Pagina pagina =
                filtrar(
                        new Deposito(),
                        entidad.getId(),
                        REGISTRO.minusDays(1),
                        REGISTRO,
                        VENCIMIENTO,
                        2,
                        null);
        assertThat(ids(pagina)).containsExactly(primera.getId(), segunda.getId());
        assertThat(pagina.haySiguiente()).isTrue();
        assertThat(pagina.siguienteCursor()).isEqualTo(segunda.getId());
        assertThat(sql.sentencias).hasSize(1);
        if (Boolean.getBoolean("deposito.mysql")) {
            verificarPlanCombinado(sql.sentencias.getFirst(), entidad.getId());
        }
        Pagina ultima =
                filtrar(
                        new Deposito(),
                        entidad.getId(),
                        REGISTRO.minusDays(1),
                        REGISTRO,
                        VENCIMIENTO,
                        2,
                        pagina.siguienteCursor());
        assertThat(ids(ultima)).containsExactly(tercera.getId());
        assertThat(ultima.haySiguiente()).isFalse();
        assertThat(ultima.siguienteCursor()).isNull();
        assertThat(
                        filtrar(
                                new Deposito(),
                                entidad.getId(),
                                REGISTRO,
                                REGISTRO,
                                VENCIMIENTO.plusDays(5),
                                2,
                                null))
                .isEqualTo(new Pagina(List.of(), false, null));
    }

    private void verificarPlanCombinado(String consultaSql, Long entidadId) {
        em.unwrap(Session.class)
                .doWork(
                        conexion -> {
                            try (var explain =
                                    conexion.prepareStatement("explain " + consultaSql)) {
                                explain.setLong(1, 0L);
                                explain.setBytes(2, "DEPOSITO".getBytes(StandardCharsets.US_ASCII));
                                explain.setLong(3, entidadId);
                                explain.setLong(4, entidadId);
                                explain.setObject(5, REGISTRO.minusDays(1), Types.DATE);
                                explain.setObject(6, REGISTRO.minusDays(1), Types.DATE);
                                explain.setObject(7, REGISTRO, Types.DATE);
                                explain.setObject(8, REGISTRO, Types.DATE);
                                explain.setObject(9, VENCIMIENTO, Types.DATE);
                                explain.setObject(10, VENCIMIENTO, Types.DATE);
                                explain.setInt(11, 3);
                                try (var plan = explain.executeQuery()) {
                                    assertThat(plan.next()).isTrue();
                                    do {
                                        LoggerFactory.getLogger(getClass())
                                                .info(
                                                        "EXPLAIN combinado tabla={} tipo={} índice={}",
                                                        plan.getString("table"),
                                                        plan.getString("type"),
                                                        plan.getString("key"));
                                    } while (plan.next());
                                }
                            }
                        });
    }

    private EntidadBeneficiaria entidad(String nombre) {
        var entidad =
                new EntidadBeneficiaria(
                        nombre, null, null, List.of(), TipoEntidadBeneficiaria.COMEDOR);
        em.persist(entidad);
        return entidad;
    }

    private Pagina filtrar(
            EstadoDonacion estado,
            Long entidad,
            LocalDate desde,
            LocalDate hasta,
            LocalDate vencimiento,
            int limite,
            Long cursor) {
        return consulta.consultar(
                new ConsultaDonacionesDepositoService.Filtro(
                        estado, entidad, desde, hasta, vencimiento),
                limite,
                cursor);
    }

    private Pagina consultar(
            EstadoDonacion estado, LocalDate vencimiento, int limite, Long cursor) {
        return consulta.consultar(
                new ConsultaDonacionesDepositoService.Filtro(estado, null, null, null, vencimiento),
                limite,
                cursor);
    }

    private DonacionSegmentada segmento(
            EstadoDonacion estado, EntidadBeneficiaria entidad, LocalDate... vencimientos) {
        var bienes = new ArrayList<Bien>();
        if (vencimientos.length == 0) {
            bienes.add(bien(null));
        }
        for (LocalDate vencimiento : vencimientos) {
            bienes.add(bien(vencimiento));
        }
        var origen = new DonacionCargada("Donación de prueba", bienes);
        var segmento = new DonacionSegmentada(subcategoria, bienes, origen, donante);
        segmento.setFecha(REGISTRO);
        segmento.setEstadoActual(estado);
        segmento.setEntidadAsignada(entidad);
        origen.agregarDonacionesSegmentadas(List.of(segmento));
        em.persist(origen);
        return segmento;
    }

    private Bien bien(LocalDate vencimiento) {
        var bien = new Bien("Arroz", null, null, "Prueba", null, 1.0, subcategoria, 1.0, 1.0);
        // Los datos históricos pueden tener fechas mezcladas dentro de un mismo segmento.
        bien.setFechaVencimiento(vencimiento);
        return bien;
    }

    private void recargar() {
        em.flush();
        em.clear();
        sql.sentencias.clear();
    }

    private static List<Long> ids(Pagina pagina) {
        return pagina.items().stream().map(Donacion::id).toList();
    }

    @Configuration
    @EnableJpaRepositories(basePackageClasses = DonacionSegmentadaRepository.class)
    @EnableTransactionManagement
    @Import(ConsultaDonacionesDepositoService.class)
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() throws SQLException {
            if (Boolean.getBoolean("deposito.mysql")) {
                return new MysqlTemporal();
            }
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:gestion_deposito;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            return ds;
        }

        @Bean
        SqlCapturado sqlCapturado() {
            return new SqlCapturado();
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(
                DataSource dataSource, SqlCapturado sql) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(dataSource);
            factory.setPackagesToScan("ar.edu.utn.frba.ddsi.donaciones.models.entities");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(
                    Map.of(
                            "hibernate.hbm2ddl.auto",
                            dataSource instanceof MysqlTemporal ? "create-only" : "create-drop",
                            "hibernate.session_factory.statement_inspector",
                            sql));
            return factory;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory factory) {
            return new JpaTransactionManager(factory);
        }
    }

    static class SqlCapturado implements StatementInspector {
        private final List<String> sentencias =
                java.util.Collections.synchronizedList(new ArrayList<>());

        List<String> capturadas() {
            synchronized (sentencias) {
                return List.copyOf(sentencias);
            }
        }

        void limpiar() {
            sentencias.clear();
        }

        @Override
        public String inspect(String sql) {
            sentencias.add(sql);
            return sql;
        }
    }

    static class MysqlTemporal extends HikariDataSource {
        private static final String OPCIONES =
                "?allowPublicKeyRetrieval=true&useSSL=false&connectTimeout=3000&socketTimeout=10000";
        private final String base =
                "jdbc:mysql://127.0.0.1:" + Integer.getInteger("deposito.mysql.port", 3306) + "/";
        private final String esquema =
                "deposito_test_" + UUID.randomUUID().toString().replace("-", "");

        MysqlTemporal() throws SQLException {
            setUsername(System.getenv().getOrDefault("DEPOSITO_MYSQL_USER", "root"));
            setPassword(System.getenv().getOrDefault("DEPOSITO_MYSQL_PASSWORD", ""));
            setJdbcUrl(base + esquema + OPCIONES);
            try (var conexion =
                            DriverManager.getConnection(
                                    base + OPCIONES, getUsername(), getPassword());
                    var consulta = conexion.createStatement()) {
                try (var version = consulta.executeQuery("select version()")) {
                    version.next();
                    assertThat(version.getString(1)).startsWith("8.0.");
                }
                consulta.executeUpdate(
                        "create database "
                                + esquema
                                + " character set utf8mb4 collate utf8mb4_0900_ai_ci");
            }
        }

        @Override
        public void close() {
            super.close();
            try (var conexion =
                            DriverManager.getConnection(
                                    base + OPCIONES, getUsername(), getPassword());
                    var consulta = conexion.createStatement()) {
                consulta.executeUpdate("drop database if exists " + esquema);
            } catch (SQLException e) {
                throw new IllegalStateException(
                        "No se pudo eliminar el esquema temporal de depósito", e);
            }
        }
    }
}
