package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.donaciones.clients.ImportacionesLoteClient;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.LectorCSV;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.schedulers.ImportacionesWorker;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.persistence.EntityManagerFactory;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Threads y transacciones reales. Optativamente ejecuta la misma suite sobre una BD MySQL nueva.
 */
@SpringJUnitConfig(ImportacionesConcurrenciaTest.Config.class)
class ImportacionesConcurrenciaTest {
    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = ImportacionRepository.class)
    @Import({ImportacionDonantesService.class, ImportacionPersistencia.class, LectorCSV.class})
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() throws SQLException {
            if (Boolean.getBoolean("importaciones.mysql")) return new MysqlTemporal();
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:importacionesConcurrencia;MODE=MySQL;DB_CLOSE_DELAY=-1");
            ds.setUsername("sa");
            return ds;
        }

        @Bean
        LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var f = new LocalContainerEntityManagerFactoryBean();
            f.setDataSource(ds);
            f.setPackagesToScan("ar.edu.utn.frba.ddsi.donaciones.models.entities");
            f.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            f.setJpaPropertyMap(
                    Map.of(
                            "hibernate.hbm2ddl.auto",
                            Boolean.getBoolean("importaciones.mysql")
                                    ? "create-only"
                                    : "create-drop"));
            return f;
        }

        @Bean
        JpaTransactionManager transactionManager(EntityManagerFactory f) {
            return new JpaTransactionManager(f);
        }

        @Bean
        ImportacionesLoteClient client() {
            return mock(ImportacionesLoteClient.class);
        }

        @Bean
        AvisoBienvenidaImportacion bienvenida() {
            return mock(AvisoBienvenidaImportacion.class);
        }
    }

    /** Solo crea y elimina su esquema aleatorio; nunca usa las bases de la aplicación. */
    static class MysqlTemporal extends HikariDataSource {
        private final String esquema =
                "importaciones_workers_test_" + UUID.randomUUID().toString().replace("-", "");

        MysqlTemporal() throws SQLException {
            setJdbcUrl(
                    "jdbc:mysql://127.0.0.1:3306/"
                            + esquema
                            + "?createDatabaseIfNotExist=true&allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC");
            setMaximumPoolSize(4);
            setMinimumIdle(0);
            setUsername(System.getenv().getOrDefault("IMPORTACIONES_MYSQL_USER", "root"));
            setPassword(System.getenv().getOrDefault("IMPORTACIONES_MYSQL_PASSWORD", "root"));
            try (var c = getConnection();
                    var s = c.createStatement();
                    var r = s.executeQuery("SELECT VERSION()")) {
                r.next();
                System.out.println(
                        "Prueba temporal de concurrencia en MySQL "
                                + r.getString(1)
                                + ": "
                                + esquema);
            }
        }

        @Override
        public void close() {
            super.close();
            // El nombre se genera localmente y no admite identificadores proporcionados por el
            // usuario.
            if (!esquema.matches("importaciones_workers_test_[0-9a-f]{32}"))
                throw new IllegalStateException("Esquema temporal inválido");
            try (var c =
                            DriverManager.getConnection(
                                    "jdbc:mysql://127.0.0.1:3306/?allowPublicKeyRetrieval=true&useSSL=false",
                                    getUsername(),
                                    getPassword());
                    var s = c.createStatement()) {
                s.executeUpdate("DROP DATABASE `" + esquema + "`");
            } catch (SQLException e) {
                throw new IllegalStateException("No se pudo eliminar la base temporal", e);
            }
        }
    }

    @Autowired ImportacionDonantesService service;
    @Autowired ImportacionPersistencia persistencia;
    @Autowired ImportacionRepository importaciones;
    @Autowired ImportacionFilaRepository filas;
    @Autowired DonanteRepository donantes;
    @Autowired LectorCSV lector;
    @Autowired ImportacionesLoteClient client;
    ImportacionesWorker coordinador;
    ExecutorRegistrado executor;
    final List<CountDownLatch> bloqueos = new ArrayList<>();
    static final String HEADER = ImportacionesPersistenciaTest.HEADER;

    @BeforeEach
    void preparar() {
        filas.deleteAll();
        importaciones.deleteAll();
        donantes.deleteAll();
        reset(client);
        when(client.ejecutar(anyString(), anyList())).thenAnswer(inv -> exitos(inv.getArgument(1)));
        configurar(2);
    }

    @AfterEach
    void cerrar() {
        bloqueos.forEach(CountDownLatch::countDown);
        if (coordinador != null) coordinador.cerrar();
    }

    void configurar(int n) {
        if (coordinador != null) coordinador.cerrar();
        executor = new ExecutorRegistrado(n);
        coordinador = coordinador(n, executor, procesador());
    }

    ImportacionLoteProcesador procesador() {
        return new ImportacionLoteProcesador(filas, persistencia, client, "30,120,600");
    }

    ImportacionesWorker coordinador(
            int n, ExecutorService pool, ImportacionLoteProcesador procesador) {
        return new ImportacionesWorker(
                importaciones, filas, persistencia, procesador, lector, n, pool);
    }

    List<Lotes.Resultado> exitos(List<ImportacionFila> fs) {
        return fs.stream().map(f -> Lotes.Resultado.ok(f.clave(), f.getNumeroRegistro())).toList();
    }

    UUID subir(int cantidad, int desde) {
        StringBuilder csv = new StringBuilder(HEADER);
        for (int n = desde; n < desde + cantidad; n++)
            csv.append("HUMANA,DNI,")
                    .append(n)
                    .append(",Persona Apellido,p")
                    .append(n)
                    .append("@ejemplo.com,\n");
        return service.importar("datos.csv", csv.toString().getBytes(StandardCharsets.UTF_8))
                .importacionId();
    }

    CountDownLatch bloqueo() {
        var l = new CountDownLatch(1);
        bloqueos.add(l);
        return l;
    }

    static void esperar(CountDownLatch l) throws InterruptedException {
        assertTrue(l.await(15, TimeUnit.SECONDS), "No se recibió la señal esperada");
    }

    static class ExecutorRegistrado extends ThreadPoolExecutor {
        final List<CountDownLatch> terminaciones = new CopyOnWriteArrayList<>();
        boolean rechazar;

        ExecutorRegistrado(int n) {
            super(n, n, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>());
        }

        @Override
        public void execute(Runnable tarea) {
            if (rechazar) {
                rechazar = false;
                throw new RejectedExecutionException("Rechazo de prueba");
            }
            CountDownLatch fin = new CountDownLatch(1);
            terminaciones.add(fin);
            super.execute(
                    () -> {
                        try {
                            tarea.run();
                        } finally {
                            fin.countDown();
                        }
                    });
        }

        void esperarTodas() throws InterruptedException {
            for (var fin : List.copyOf(terminaciones)) esperar(fin);
        }

        void esperarTarea(int n) throws InterruptedException {
            esperar(terminaciones.get(n));
        }
    }

    @Test
    void dosLotesDelMismoCsvTrabajanEnParaleloYElTerceroEsperaSinDuplicaciones() throws Exception {
        CountDownLatch iniciados = new CountDownLatch(2), tercero = new CountDownLatch(1);
        CountDownLatch liberarPrimero = bloqueo(), liberarSegundo = bloqueo();
        AtomicInteger activas = new AtomicInteger(), maximo = new AtomicInteger();
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv -> {
                            String etapa = inv.getArgument(0);
                            List<ImportacionFila> fs = inv.getArgument(1);
                            if (etapa.equals("CREAR_CUENTA")) {
                                int n = activas.incrementAndGet();
                                maximo.accumulateAndGet(n, Math::max);
                                long lote = fs.getFirst().getLote();
                                if (lote <= 2) {
                                    iniciados.countDown();
                                    esperar(lote == 1 ? liberarPrimero : liberarSegundo);
                                } else tercero.countDown();
                            }
                            if (etapa.equals("ACTIVAR_CUENTA")) activas.decrementAndGet();
                            return exitos(fs);
                        });
        UUID id = subir(501, 1);
        coordinador.ejecutar();
        esperar(iniciados);
        assertEquals(500, service.obtener(id).getUltimoRegistro());
        assertEquals(2, executor.terminaciones.size());
        for (int n = 0; n < 5; n++) coordinador.ejecutar();
        verify(client, times(2)).ejecutar(eq("CREAR_CUENTA"), anyList());
        assertEquals(500, filas.count());
        liberarPrimero.countDown();
        executor.esperarTarea(0);
        assertEquals("EN_PROCESO", service.obtener(id).getEstado());
        coordinador.ejecutar();
        esperar(tercero);
        executor.esperarTarea(2);
        assertEquals(251, service.obtener(id).getCompletos());
        assertEquals(250, service.obtener(id).getPendientes());
        liberarSegundo.countDown();
        executor.esperarTodas();
        coordinador.ejecutar();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        assertEquals(501, service.obtener(id).getCompletos());
        assertEquals(2, maximo.get());
        assertEquals(501, filas.count());
        assertEquals(501, donantes.count());
        verify(client, times(12)).ejecutar(anyString(), anyList());
    }

    @Test
    void unaImportacionNoEsperaAQueTermineLaOtra() throws Exception {
        UUID a = subir(1, 1), b = subir(1, 2);
        CountDownLatch iniciados = new CountDownLatch(2), liberarA = bloqueo();
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv -> {
                            List<ImportacionFila> fs = inv.getArgument(1);
                            if (inv.getArgument(0).equals("CREAR_CUENTA")) {
                                iniciados.countDown();
                                if (fs.getFirst().getImportacionId().equals(a)) esperar(liberarA);
                            }
                            return exitos(fs);
                        });
        coordinador.ejecutar();
        esperar(iniciados);
        executor.esperarTarea(1);
        assertEquals("FINALIZADA", service.obtener(b).getEstado());
        assertEquals("EN_PROCESO", service.obtener(a).getEstado());
        liberarA.countDown();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(a).getEstado());
    }

    @Test
    void unReintentoLiberaElWorkerYRetomaUnicamenteSuEtapa() throws Exception {
        configurar(1);
        AtomicBoolean fallar = new AtomicBoolean(true);
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv -> {
                            List<ImportacionFila> fs = inv.getArgument(1);
                            if (inv.getArgument(0).equals("SINCRONIZAR_CONTACTO")
                                    && fallar.getAndSet(false))
                                return fs.stream()
                                        .map(
                                                f ->
                                                        f.getNumeroRegistro() == 1
                                                                ? Lotes.Resultado.error(
                                                                        f.clave(), "ERROR_TEMPORAL")
                                                                : Lotes.Resultado.ok(
                                                                        f.clave(), null))
                                        .toList();
                            return exitos(fs);
                        });
        UUID id = subir(251, 1);
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals(249, service.obtener(id).getCompletos());
        assertEquals(1, service.obtener(id).getPendientes());
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals(250, service.obtener(id).getCompletos());
        var f =
                filas.findAll().stream()
                        .filter(x -> x.getEstado().equals("PENDIENTE"))
                        .findFirst()
                        .orElseThrow();
        f.setProximoIntento(Instant.EPOCH);
        filas.save(f);
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        assertEquals(251, service.obtener(id).getCompletos());
        verify(client, times(2)).ejecutar(eq("CREAR_CUENTA"), anyList());
        verify(client, times(3)).ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList());
    }

    @Test
    void unaExcepcionLiberaReservaYCupoParaRetomarDesdeLaBd() throws Exception {
        coordinador.cerrar();
        executor = new ExecutorRegistrado(1);
        var real = procesador();
        var falla = mock(ImportacionLoteProcesador.class);
        AtomicBoolean primera = new AtomicBoolean(true);
        doAnswer(
                        inv -> {
                            if (primera.getAndSet(false))
                                throw new IllegalStateException("Falla inesperada");
                            real.procesar(inv.getArgument(0), inv.getArgument(1));
                            return null;
                        })
                .when(falla)
                .procesar(any(), anyLong());
        coordinador = coordinador(1, executor, falla);
        UUID id = subir(1, 1);
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals(1, service.obtener(id).getPendientes());
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        verify(client, times(4)).ejecutar(anyString(), anyList());
        assertEquals(1, donantes.count());
    }

    @Test
    void rechazoDeTareaNoPierdeElLoteNiElCupo() throws Exception {
        configurar(1);
        executor.rechazar = true;
        UUID id = subir(1, 1);
        coordinador.ejecutar();
        assertEquals(1, service.obtener(id).getPendientes());
        assertEquals(0, executor.terminaciones.size());
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        assertEquals(1, donantes.count());
    }

    @Test
    void archivoIlegibleNoSeReactivaCuandoFinalizaElLoteAsignado() throws Exception {
        CountDownLatch iniciado = new CountDownLatch(1), liberar = bloqueo();
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv -> {
                            if (inv.getArgument(0).equals("CREAR_CUENTA")) {
                                iniciado.countDown();
                                esperar(liberar);
                            }
                            return exitos(inv.getArgument(1));
                        });
        StringBuilder csv = new StringBuilder(HEADER);
        for (int n = 1; n <= 250; n++)
            csv.append("HUMANA,DNI,")
                    .append(n)
                    .append(",Persona Apellido,p")
                    .append(n)
                    .append("@ejemplo.com,\n");
        csv.append("\"sin cerrar");
        UUID id =
                service.importar("fallido.csv", csv.toString().getBytes(StandardCharsets.UTF_8))
                        .importacionId();
        coordinador.ejecutar();
        esperar(iniciado);
        var fallida = service.obtener(id);
        assertEquals("FALLIDA", fallida.getEstado());
        var fecha = fallida.getFinalizadaEn();
        var error = fallida.getErrorGeneral();
        liberar.countDown();
        executor.esperarTodas();
        coordinador.ejecutar();
        var finalizada = service.obtener(id);
        assertEquals("FALLIDA", finalizada.getEstado());
        assertEquals(250, finalizada.getCompletos());
        assertEquals(fecha, finalizada.getFinalizadaEn());
        assertEquals(error, finalizada.getErrorGeneral());
        verify(client, times(4)).ejecutar(anyString(), anyList());
    }

    @Test
    void lotesSoloInvalidosRespetanElLimiteDePreparacionYNoOcupanWorkers() {
        StringBuilder csv = new StringBuilder(HEADER);
        for (int n = 1; n <= 501; n++)
            csv.append("HUMANA,DNI,").append(n).append(",Persona,invalido,\n");
        UUID id =
                service.importar("invalidos.csv", csv.toString().getBytes(StandardCharsets.UTF_8))
                        .importacionId();
        coordinador.ejecutar();
        assertEquals(500, service.obtener(id).getUltimoRegistro());
        assertEquals(0, executor.terminaciones.size());
        coordinador.ejecutar();
        assertEquals("FINALIZADA_CON_ERRORES", service.obtener(id).getEstado());
        assertEquals(501, service.obtener(id).getErrores());
        verifyNoInteractions(client);
    }

    @Test
    void rotaPrioridadParaQueUnArchivoGrandeNoPostergueUnoPequeno() throws Exception {
        configurar(1);
        UUID grande = subir(501, 1), pequeno = subir(1, 9999);
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals(250, service.obtener(grande).getCompletos());
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(pequeno).getEstado());
        assertEquals(250, service.obtener(grande).getCompletos());
    }

    @Test
    void confirmaResultadosConcurrentesSinPerderContadoresNiFinalizarAntes() throws Exception {
        UUID id =
                service.importar("dos-lotes.csv", HEADER.getBytes(StandardCharsets.UTF_8))
                        .importacionId();
        LectorCSV.Lote primero = leerUno(1, 1), segundo = leerUno(2, 251);
        persistencia.guardarLote(id, 0, primero);
        persistencia.guardarLote(id, 1, segundo);
        CyclicBarrier barrera = new CyclicBarrier(2);
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv -> {
                            barrera.await(15, TimeUnit.SECONDS);
                            return exitos(inv.getArgument(1));
                        });
        var p = procesador();
        executor.execute(() -> p.procesar(id, 1));
        executor.execute(() -> p.procesar(id, 2));
        executor.esperarTodas();
        assertEquals(2, service.obtener(id).getCompletos());
        assertEquals(0, service.obtener(id).getPendientes());
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
    }

    LectorCSV.Lote leerUno(int documento, long numero) {
        String csv =
                HEADER
                        + "HUMANA,DNI,"
                        + documento
                        + ",Persona Apellido,p"
                        + documento
                        + "@ejemplo.com,\n";
        try (var c =
                lector.abrir(
                        new java.io.ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)),
                        0)) {
            var fila = c.siguiente(250).filas().getFirst();
            return new LectorCSV.Lote(
                    List.of(new LectorCSV.Fila(numero, fila.donante(), null)), numero > 1);
        }
    }

    @Test
    void validaCantidadDeWorkersYElProcesadorRespetaInterrupciones() {
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ImportacionesWorker(
                                importaciones, filas, persistencia, procesador(), lector, 0));
        assertThrows(
                IllegalArgumentException.class,
                () ->
                        new ImportacionesWorker(
                                importaciones, filas, persistencia, procesador(), lector, -1));
        Thread.currentThread().interrupt();
        try {
            procesador().procesar(UUID.randomUUID(), 1);
            verifyNoInteractions(client);
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void interrumpirLaPeticionNoIniciaOtraEtapaYPermiteRecuperarElLote() throws Exception {
        configurar(1);
        UUID id = subir(1, 1);
        when(client.ejecutar(eq("CREAR_CUENTA"), anyList()))
                .thenAnswer(
                        inv -> {
                            Thread.currentThread().interrupt();
                            return exitos(inv.getArgument(1));
                        });
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("CREAR_CUENTA", filas.findAll().getFirst().getEtapa());
        assertEquals(1, service.obtener(id).getPendientes());
        verify(client, never()).ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList());
        doAnswer(inv -> exitos(inv.getArgument(1)))
                .when(client)
                .ejecutar(eq("CREAR_CUENTA"), anyList());
        coordinador.ejecutar();
        executor.esperarTodas();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
    }

    @Test
    void apagadoInterrumpeLasTareasSiSeAgotaLaEsperaDeTreintaSegundos() throws Exception {
        var pool = mock(ExecutorService.class);
        when(pool.awaitTermination(30, TimeUnit.SECONDS)).thenReturn(false);
        var c = coordinador(1, pool, procesador());
        c.cerrar();
        c.cerrar();
        c.ejecutar();
        var orden = inOrder(pool);
        orden.verify(pool).shutdown();
        orden.verify(pool).awaitTermination(30, TimeUnit.SECONDS);
        orden.verify(pool).shutdownNow();
        verifyNoMoreInteractions(pool);
    }

    @Test
    void apagadoEsOrdenadoYNoAdmiteNuevasAsignaciones() throws Exception {
        UUID id = subir(1, 1);
        coordinador.ejecutar();
        coordinador.cerrar();
        assertTrue(executor.isTerminated());
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        subir(1, 2);
        coordinador.ejecutar();
        assertEquals(1, executor.terminaciones.size());
    }
}
