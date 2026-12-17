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
import java.time.Instant;
import java.util.*;
import javax.sql.DataSource;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@SpringJUnitConfig(ImportacionesPersistenciaTest.Config.class)
class ImportacionesPersistenciaTest {
    static final List<String> SQL = new java.util.concurrent.CopyOnWriteArrayList<>();

    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses = ImportacionRepository.class)
    @Import({ImportacionDonantesService.class, ImportacionPersistencia.class, LectorCSV.class})
    static class Config {
        @Bean(destroyMethod = "close")
        HikariDataSource dataSource() {
            var ds = new HikariDataSource();
            ds.setJdbcUrl("jdbc:h2:mem:importaciones;MODE=MySQL;DB_CLOSE_DELAY=-1");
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
                            "create-drop",
                            "hibernate.session_factory.statement_inspector",
                            (org.hibernate.resource.jdbc.spi.StatementInspector)
                                    sql -> {
                                        SQL.add(sql);
                                        return sql;
                                    }));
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

    @Autowired ImportacionDonantesService service;
    @Autowired ImportacionPersistencia persistencia;
    @Autowired ImportacionRepository importaciones;
    @Autowired ImportacionFilaRepository filas;
    @Autowired DonanteRepository donantes;
    @Autowired LectorCSV lector;
    @Autowired ImportacionesLoteClient client;
    @Autowired AvisoBienvenidaImportacion bienvenida;
    ImportacionesWorker worker;
    static final String HEADER =
            "TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n";

    @BeforeEach
    void preparar() {
        if (worker != null) worker.cerrar();
        filas.deleteAll();
        importaciones.deleteAll();
        donantes.deleteAll();
        reset(client, bienvenida);
        when(client.ejecutar(anyString(), anyList()))
                .thenAnswer(
                        inv ->
                                ((List<ImportacionFila>) inv.getArgument(1))
                                        .stream()
                                                .map(
                                                        f ->
                                                                Lotes.Resultado.ok(
                                                                        f.clave(),
                                                                        Math.abs(
                                                                                        f.getId()
                                                                                                        .getLeastSignificantBits()
                                                                                                % 100000)
                                                                                + 1))
                                                .toList());
        worker = nuevoWorker();
    }

    @AfterEach
    void cerrar() {
        worker.cerrar();
    }

    ImportacionesWorker nuevoWorker() {
        return new ImportacionesWorker(
                importaciones,
                filas,
                persistencia,
                new ImportacionLoteProcesador(filas, persistencia, client, "30,120,600"),
                lector,
                1,
                new ExecutorDirecto());
    }

    /** La suite secuencial controla cada tick; la suite de concurrencia utiliza threads reales. */
    static class ExecutorDirecto extends java.util.concurrent.AbstractExecutorService {
        private boolean cerrado;

        public void shutdown() {
            cerrado = true;
        }

        public List<Runnable> shutdownNow() {
            cerrado = true;
            return List.of();
        }

        public boolean isShutdown() {
            return cerrado;
        }

        public boolean isTerminated() {
            return cerrado;
        }

        public boolean awaitTermination(long timeout, java.util.concurrent.TimeUnit unit) {
            return cerrado;
        }

        public void execute(Runnable tarea) {
            if (cerrado) throw new java.util.concurrent.RejectedExecutionException();
            tarea.run();
        }
    }

    String registro(int n) {
        return "HUMANA,DNI," + n + ",Persona Apellido,p" + n + "@ejemplo.com,\n";
    }

    UUID subir(String csv) {
        return service.importar("donantes.csv", csv.getBytes(StandardCharsets.UTF_8))
                .importacionId();
    }

    void habilitarReintentos() {
        var lista = filas.findAll();
        lista.forEach(f -> f.setProximoIntento(Instant.EPOCH));
        filas.saveAll(lista);
    }

    @Test
    void loteDe250HaceCuatroPeticionesY251HaceOcho() {
        for (int cantidad : List.of(250, 251)) {
            preparar();
            StringBuilder csv = new StringBuilder(HEADER);
            for (int n = 1; n <= cantidad; n++) csv.append(registro(n));
            UUID id = subir(csv.toString());
            worker.ejecutar();
            worker.cerrar();
            worker = nuevoWorker();
            worker.ejecutar();
            var resumen = service.obtener(id);
            assertEquals("FINALIZADA", resumen.getEstado());
            assertEquals(cantidad, resumen.getCompletos());
            assertEquals(0, resumen.getPendientes());
            assertEquals(cantidad, donantes.count());
            verify(client, times(cantidad == 250 ? 4 : 8)).ejecutar(anyString(), anyList());
            assertTrue(
                    service.listar(0, 20).contenido().stream().anyMatch(i -> i.getId().equals(id)));
        }
    }

    @Test
    void peticionesHttpRealesSonCuatroPorLoteConTokenYResultadosCorrelacionados() throws Exception {
        var server =
                com.sun.net.httpserver.HttpServer.create(
                        new java.net.InetSocketAddress("127.0.0.1", 0), 0);
        var mapper = new tools.jackson.databind.ObjectMapper();
        var paths = new ArrayList<String>();
        var tamanos = new ArrayList<Integer>();
        var error = new java.util.concurrent.atomic.AtomicReference<Throwable>();
        server.createContext(
                "/",
                exchange -> {
                    try {
                        assertEquals(
                                "interno",
                                exchange.getRequestHeaders().getFirst("X-Internal-Token"));
                        var registros = mapper.readTree(exchange.getRequestBody());
                        assertTrue(registros.isArray());
                        paths.add(
                                exchange.getRequestMethod()
                                        + " "
                                        + exchange.getRequestURI().getPath());
                        tamanos.add(registros.size());
                        List<Map<String, Object>> resultados = new ArrayList<>();
                        for (var r : registros)
                            resultados.add(
                                    Map.of(
                                            "clave",
                                            r.get("clave").asString(),
                                            "exito",
                                            true,
                                            "usuarioAuthId",
                                            1L));
                        byte[] body = mapper.writeValueAsBytes(resultados);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(200, body.length);
                        exchange.getResponseBody().write(body);
                    } catch (Throwable e) {
                        error.set(e);
                        exchange.sendResponseHeaders(500, -1);
                    } finally {
                        exchange.close();
                    }
                });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            var real =
                    new ImportacionesLoteClient(
                            RestClient.builder(), url, url, url, "interno", "inicial123", 10);
            when(client.ejecutar(anyString(), anyList()))
                    .thenAnswer(inv -> real.ejecutar(inv.getArgument(0), inv.getArgument(1)));
            for (int cantidad : List.of(250, 251)) {
                paths.clear();
                tamanos.clear();
                StringBuilder csv = new StringBuilder(HEADER);
                for (int n = 1; n <= cantidad; n++) csv.append(registro(cantidad * 1000 + n));
                UUID id = subir(csv.toString());
                worker.ejecutar();
                worker.ejecutar();
                assertNull(error.get());
                assertEquals(cantidad, service.obtener(id).getCompletos());
                assertEquals(cantidad == 250 ? 4 : 8, paths.size());
                assertEquals(
                        List.of(
                                "POST /auth/users/lote",
                                "POST /contactos/lote",
                                "POST /perfiles/lote",
                                "PATCH /auth/users/lote/activar"),
                        paths.subList(0, 4));
                assertTrue(tamanos.subList(0, 4).stream().allMatch(n -> n == 250));
                if (cantidad == 251)
                    assertTrue(tamanos.subList(4, 8).stream().allMatch(n -> n == 1));
            }
        } finally {
            server.stop(0);
        }
    }

    @Test
    void duplicadosSeOmitenDentroDelArchivoEntreLotesYContraLaBase() {
        UUID previa = subir(HEADER + registro(1));
        worker.ejecutar();
        assertEquals(1, service.obtener(previa).getCompletos());
        StringBuilder csv = new StringBuilder(HEADER);
        for (int n = 1; n <= 250; n++) csv.append(registro(n));
        csv.append(registro(2)).append("HUMANA,DNI,999,Persona,sin-email,\n");
        UUID id = subir(csv.toString());
        worker.ejecutar();
        worker.ejecutar();
        var r = service.obtener(id);
        assertEquals(249, r.getCompletos());
        assertEquals(2, r.getDuplicados());
        assertEquals(1, r.getErrores());
        assertEquals("FINALIZADA_CON_ERRORES", r.getEstado());
        assertEquals(250, donantes.count());
    }

    @Test
    void soloLasCuentasQueQuedanActivasRecibenSusCredenciales() {
        subir(HEADER + registro(1));
        worker.ejecutar();
        reset(bienvenida);
        when(client.ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList()))
                .thenAnswer(
                        inv ->
                                ((List<ImportacionFila>) inv.getArgument(1))
                                        .stream()
                                                .map(
                                                        f ->
                                                                f.getDocumento().equals("3")
                                                                        ? Lotes.Resultado.error(
                                                                                f.clave(),
                                                                                "VALIDACION_O_CONFLICTO")
                                                                        : Lotes.Resultado.ok(
                                                                                f.clave(), null))
                                                .toList());
        UUID id =
                subir(
                        HEADER
                                + registro(1)
                                + registro(2)
                                + registro(3)
                                + "HUMANA,DNI,999,Persona,sin-email,\n");
        worker.ejecutar();

        var r = service.obtener(id);
        assertEquals(1, r.getCompletos());
        assertEquals(1, r.getDuplicados());
        assertEquals(2, r.getErrores());
        var avisadas = org.mockito.ArgumentCaptor.forClass(ImportacionFila.class);
        verify(bienvenida, times(1)).enviar(avisadas.capture());
        assertEquals("p2@ejemplo.com", avisadas.getValue().getEmail());
        assertEquals("COMPLETO", avisadas.getValue().getEstado());
    }

    @Test
    void perdidaDeRespuestaYReinicioNoDuplicanYSeRetomaLaEtapaPendiente() {
        Map<String, Long> cuentas = new HashMap<>();
        when(client.ejecutar(eq("CREAR_CUENTA"), anyList()))
                .thenAnswer(
                        inv -> {
                            List<ImportacionFila> fs = inv.getArgument(1);
                            fs.forEach(
                                    f ->
                                            cuentas.computeIfAbsent(
                                                    f.clave(), k -> (long) cuentas.size() + 1));
                            throw new ResourceAccessException("Respuesta perdida");
                        });
        UUID id = subir(HEADER + registro(1));
        worker.ejecutar();
        assertEquals("EN_PROCESO", service.obtener(id).getEstado());
        assertEquals(1, service.obtener(id).getPendientes());
        var f = filas.findAll().getFirst();
        assertEquals("CREAR_CUENTA", f.getEtapa());
        assertTrue(f.getProximoIntento().isAfter(Instant.now()));
        worker.cerrar();
        worker = nuevoWorker();
        habilitarReintentos();
        when(client.ejecutar(eq("CREAR_CUENTA"), anyList()))
                .thenAnswer(
                        inv ->
                                ((List<ImportacionFila>) inv.getArgument(1))
                                        .stream()
                                                .map(
                                                        x ->
                                                                Lotes.Resultado.ok(
                                                                        x.clave(),
                                                                        cuentas.get(x.clave())))
                                                .toList());
        worker.ejecutar();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        assertEquals(1, cuentas.size());
        assertEquals(1, donantes.count());
        assertEquals(1, filas.count());
        assertEquals(1L, filas.findAll().getFirst().getUsuarioAuthId());
    }

    @Test
    void fallasParcialesNoFrenanOtrasFilasYAgotanTresReintentos() {
        when(client.ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList()))
                .thenAnswer(
                        inv ->
                                ((List<ImportacionFila>) inv.getArgument(1))
                                        .stream()
                                                .map(
                                                        f ->
                                                                f.getDocumento().equals("1")
                                                                        ? Lotes.Resultado.error(
                                                                                f.clave(),
                                                                                "ERROR_TEMPORAL")
                                                                        : Lotes.Resultado.ok(
                                                                                f.clave(), null))
                                                .toList());
        UUID id = subir(HEADER + registro(1) + registro(2));
        worker.ejecutar();
        assertEquals(1, service.obtener(id).getCompletos());
        assertEquals(1, service.obtener(id).getPendientes());
        worker.cerrar();
        worker = nuevoWorker();
        for (int n = 0; n < 3; n++) {
            habilitarReintentos();
            worker.ejecutar();
        }
        var r = service.obtener(id);
        assertEquals("FINALIZADA_CON_ERRORES", r.getEstado());
        assertEquals(1, r.getErrores());
        verify(client, times(1)).ejecutar(eq("CREAR_CUENTA"), anyList());
        verify(client, times(4)).ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList());
        verify(client, times(1))
                .ejecutar(
                        eq("ACTIVAR_CUENTA"),
                        argThat(fs -> fs.size() == 1 && fs.getFirst().getDocumento().equals("2")));
    }

    @Test
    void errorDefinitivoNoSeReintentaYRespuestaIncompletaQuedaPendiente() {
        when(client.ejecutar(eq("CREAR_CUENTA"), anyList()))
                .thenAnswer(
                        inv -> {
                            List<ImportacionFila> fs = inv.getArgument(1);
                            return List.of(
                                    Lotes.Resultado.error(
                                            fs.getFirst().clave(), "VALIDACION_O_CONFLICTO"));
                        });
        UUID id = subir(HEADER + registro(1) + registro(2));
        worker.ejecutar();
        assertEquals(1, service.obtener(id).getErrores());
        assertEquals(1, service.obtener(id).getPendientes());
        verify(client, never()).ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList());
    }

    @Test
    void archivoIlegibleConservaLoteCompletadoYUnArchivoSoloConEncabezadoFinaliza() {
        UUID vacio = subir(HEADER);
        worker.ejecutar();
        assertEquals("FINALIZADA", service.obtener(vacio).getEstado());
        StringBuilder csv = new StringBuilder(HEADER);
        for (int n = 1; n <= 250; n++) csv.append(registro(n));
        csv.append("\"campo sin cerrar");
        UUID id = subir(csv.toString());
        worker.ejecutar();
        worker.ejecutar();
        assertEquals("FALLIDA", service.obtener(id).getEstado());
        assertEquals(250, service.obtener(id).getCompletos());
        assertNotNull(service.obtener(id).getErrorGeneral());
    }

    @Test
    void registrosConSaltosDeLineaBomYJuridicosMantienenNumeroYVinculanRepresentante() {
        String csv =
                "\uFEFF"
                        + HEADER
                        + "JURIDICA,CUIT,30-123,\"Organización\nSolidaria\",org@ejemplo.com,\n"
                        + registro(2);
        UUID id = subir(csv);
        worker.ejecutar();
        assertEquals("FINALIZADA", service.obtener(id).getEstado());
        assertEquals(2, service.obtener(id).getCompletos());
        var juridico =
                filas.findAll().stream()
                        .filter(f -> f.getDocumento().equals("30123"))
                        .findFirst()
                        .orElseThrow();
        assertEquals(1, juridico.getNumeroRegistro());
        assertEquals("REPRESENTANTE_DONANTE_JURIDICO", juridico.getRol());
        var tx = new org.springframework.transaction.support.TransactionTemplate(manager);
        tx.executeWithoutResult(
                status -> {
                    var d =
                            (ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteJuridico)
                                    donantes.findById(juridico.getDonanteId()).orElseThrow();
                    assertEquals(
                            juridico.getUsuarioAuthId(),
                            d.getRepresentantes().getFirst().getUsuarioAuthId());
                });
    }

    @Autowired org.springframework.transaction.PlatformTransactionManager manager;

    @Test
    void camposDemasiadoLargosQuedanInvalidosSinBloquearElLote() {
        UUID id =
                subir(
                        HEADER
                                + "HUMANA,DNI,"
                                + "1".repeat(256)
                                + ",Persona,p@ejemplo.com,\n"
                                + "HUMANA,DNI,2,Persona,p2@ejemplo.com,"
                                + "1".repeat(256)
                                + "\n"
                                + registro(3));
        worker.ejecutar();
        assertEquals("FINALIZADA_CON_ERRORES", service.obtener(id).getEstado());
        assertEquals(2, service.obtener(id).getErrores());
        assertEquals(1, service.obtener(id).getCompletos());
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.ValueSource(ints = {400, 409, 422, 408, 429, 500, 503})
    void diferenciaErroresHttpDefinitivosYTransitorios(int status) {
        when(client.ejecutar(eq("SINCRONIZAR_CONTACTO"), anyList()))
                .thenThrow(
                        org.springframework.web.client.HttpClientErrorException.create(
                                org.springframework.http.HttpStatus.valueOf(status),
                                "error",
                                org.springframework.http.HttpHeaders.EMPTY,
                                new byte[0],
                                StandardCharsets.UTF_8));
        UUID id = subir(HEADER + registro(1));
        worker.ejecutar();
        boolean transitorio = status == 408 || status == 429 || status >= 500;
        assertEquals(transitorio ? 1 : 0, service.obtener(id).getPendientes());
        assertEquals(transitorio ? 0 : 1, service.obtener(id).getErrores());
        assertEquals("SINCRONIZAR_CONTACTO", filas.findAll().getFirst().getEtapa());
        verify(client, never()).ejecutar(eq("CREAR_PERFIL"), anyList());
    }

    @Test
    void apiSerializaResumenSinArchivoNiDatosPersonalesYDevuelve404() throws Exception {
        UUID id = subir(HEADER + registro(1));
        var mvc =
                org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(
                                new ar.edu.utn.frba.ddsi.donaciones.controllers
                                        .ImportacionesController(service))
                        .setControllerAdvice(
                                new ar.edu.utn.frba.ddsi.donaciones.controllers.advice
                                        .GlobalExceptionHandler())
                        .build();
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                "/importaciones/" + id))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isOk())
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.lecturaTerminada")
                                .value(false))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.contenido")
                                .doesNotExist())
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath(
                                        "$.filas")
                                .doesNotExist());
        mvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
                                "/importaciones/" + UUID.randomUUID()))
                .andExpect(
                        org.springframework.test.web.servlet.result.MockMvcResultMatchers.status()
                                .isNotFound());
    }

    @Test
    void historialPaginaVeinteImportacionesSinFiltrarPorAutor() {
        Set<UUID> ids = new HashSet<>();
        for (int n = 0; n < 21; n++) ids.add(subir(HEADER));
        var primera = service.listar(0, 20);
        var segunda = service.listar(1, 20);
        assertEquals(21, primera.totalElementos());
        assertEquals(2, primera.totalPaginas());
        assertEquals(20, primera.contenido().size());
        assertEquals(1, segunda.contenido().size());
        Set<UUID> leidas = new HashSet<>();
        primera.contenido().forEach(i -> leidas.add(i.getId()));
        segunda.contenido().forEach(i -> leidas.add(i.getId()));
        assertEquals(ids, leidas);
    }

    @Test
    void consultasDeSeguimientoNoSeleccionanElArchivo() {
        UUID id = subir(HEADER + registro(1));
        SQL.clear();
        service.obtener(id);
        service.listar(0, 20);
        assertFalse(SQL.isEmpty());
        assertTrue(
                SQL.stream().noneMatch(sql -> sql.toLowerCase().contains("contenido")),
                SQL.toString());
    }

    @Test
    void validaExtensionVacioTamanoYEncabezados() {
        assertThrows(RuntimeException.class, () -> service.importar("x.txt", new byte[] {1}));
        assertThrows(RuntimeException.class, () -> service.importar("x.csv", new byte[0]));
        assertThrows(
                RuntimeException.class,
                () -> service.importar("x.csv", new byte[10 * 1024 * 1024 + 1]));
        UUID id = subir("archivo sin encabezados\n");
        worker.ejecutar();
        assertEquals("FALLIDA", service.obtener(id).getEstado());
        verifyNoInteractions(client);
    }

    @Test
    void checkpointYDonantesSeConfirmanEnLaMismaTransaccion() {
        UUID id = subir(HEADER + registro(1));
        var lote =
                lector.abrir(
                        new java.io.ByteArrayInputStream(
                                (HEADER + registro(1)).getBytes(StandardCharsets.UTF_8)),
                        0);
        var datos = lote.siguiente(250);
        lote.close();
        persistencia.guardarLote(id, 0, datos);
        assertThrows(RuntimeException.class, () -> persistencia.guardarLote(id, 0, datos));
        assertEquals(1, filas.count());
        assertEquals(1, donantes.count());
        assertEquals(1, service.obtener(id).getUltimoRegistro());
    }
}
