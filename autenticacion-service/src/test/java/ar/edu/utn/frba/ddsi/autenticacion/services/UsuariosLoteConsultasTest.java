package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.hibernate.resource.jdbc.spi.StatementInspector;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Cuenta SQL real sin convertir la prueba de consultas en un benchmark de BCrypt. */
@SpringBootTest(
        properties = {
            "spring.datasource.url=jdbc:h2:mem:auth-lotes-consultas;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
            "spring.jpa.properties.hibernate.session_factory.statement_inspector=ar.edu.utn.frba.ddsi.autenticacion.services.UsuariosLoteConsultasTest$Sql"
        })
public class UsuariosLoteConsultasTest {
    public static class Sql implements StatementInspector {
        static final ThreadLocal<List<String>> consultas = ThreadLocal.withInitial(ArrayList::new);

        public String inspect(String sql) {
            if (sql.stripLeading().toLowerCase(Locale.ROOT).startsWith("select"))
                consultas.get().add(sql);
            return sql;
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        CodificadorPrueba codificadorPrueba() {
            return new CodificadorPrueba();
        }
    }

    static class CodificadorPrueba implements PasswordEncoder {
        final AtomicInteger llamadas = new AtomicInteger();
        final AtomicBoolean fallarSiguiente = new AtomicBoolean();
        volatile CyclicBarrier barrera;

        public String encode(CharSequence raw) {
            int n = llamadas.incrementAndGet();
            if (fallarSiguiente.getAndSet(false))
                throw new IllegalStateException("Falla de prueba");
            var b = barrera;
            if (b != null) {
                try {
                    b.await(15, TimeUnit.SECONDS);
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }
            return "hash-prueba-" + n;
        }

        public boolean matches(CharSequence raw, String encoded) {
            return "inicial123".contentEquals(raw) && encoded.startsWith("hash-prueba-");
        }
    }

    @Autowired UsuariosLoteService service;
    @Autowired UsuariosRepository repo;
    @Autowired CodificadorPrueba encoder;

    @BeforeEach
    void limpiar() {
        encoder.barrera = null;
        encoder.fallarSiguiente.set(false);
        repo.deleteAll();
        Sql.consultas.get().clear();
    }

    Lotes.Cuenta cuenta(int n, String email) {
        return new Lotes.Cuenta("csv:" + n, email, "inicial123", "DONANTE_HUMANO");
    }

    List<Lotes.Cuenta> lote(int cantidad) {
        return java.util.stream.IntStream.range(0, cantidad)
                .mapToObj(n -> cuenta(n, "lote" + n + "@ejemplo.com"))
                .toList();
    }

    void comprobarDosConsultas() {
        var consultas = List.copyOf(Sql.consultas.get());
        assertEquals(2, consultas.size(), consultas.toString());
        assertTrue(
                consultas.stream().noneMatch(s -> s.contains("usuario_permiso")),
                consultas.toString());
    }

    @Test
    void dosSelectPara250CuentasNuevasSinCargarPermisosYConUnHashPorCuenta() {
        int antes = encoder.llamadas.get();
        var resultados = service.crear(lote(250));
        assertTrue(resultados.stream().allMatch(Lotes.Resultado::exito));
        comprobarDosConsultas();
        assertEquals(250, encoder.llamadas.get() - antes);
        assertEquals(250, repo.count());
    }

    @Test
    void repetir250CuentasUsaDosSelectDevuelveLosMismosIdsYNoGeneraOtrosHashes() {
        var cuentas = lote(250);
        var original = service.crear(cuentas);
        int antes = encoder.llamadas.get();
        Sql.consultas.get().clear();
        assertEquals(original, service.crear(cuentas));
        comprobarDosConsultas();
        assertEquals(antes, encoder.llamadas.get());
        assertEquals(250, repo.count());
    }

    @Test
    void emailsRepetidosNormalizadosSeDetectanDentroDelLote() {
        var resultados =
                service.crear(
                        List.of(
                                cuenta(1, "persona@ejemplo.com"),
                                cuenta(2, "PERSONA@ejemplo.com"),
                                cuenta(3, "otra@ejemplo.com")));
        comprobarDosConsultas();
        assertTrue(resultados.get(0).exito());
        assertFalse(resultados.get(1).exito());
        assertEquals("VALIDACION_O_CONFLICTO", resultados.get(1).codigo());
        assertTrue(resultados.get(2).exito());
        assertEquals(2, repo.count());
    }

    @Test
    void emailExistenteDeOtraClaveNoImpideCrearElResto() {
        service.crear(List.of(cuenta(1, "persona@ejemplo.com")));
        Sql.consultas.get().clear();
        var resultados =
                service.crear(
                        List.of(cuenta(2, "PERSONA@ejemplo.com"), cuenta(3, "otra@ejemplo.com")));
        comprobarDosConsultas();
        assertFalse(resultados.getFirst().exito());
        assertTrue(resultados.getLast().exito());
        assertEquals(2, repo.count());
    }

    @Test
    void filaInvalidaOFallidaNoReservaElEmailParaLasSiguientes() {
        var invalida =
                new Lotes.Cuenta("csv:invalida", "persona@ejemplo.com", null, "DONANTE_HUMANO");
        var resultados = service.crear(List.of(invalida, cuenta(1, "persona@ejemplo.com")));
        assertFalse(resultados.getFirst().exito());
        assertTrue(resultados.getLast().exito());
        encoder.fallarSiguiente.set(true);
        var parciales =
                service.crear(
                        List.of(cuenta(2, "otra@ejemplo.com"), cuenta(3, "otra@ejemplo.com")));
        assertEquals("ERROR_TEMPORAL", parciales.getFirst().codigo());
        assertTrue(parciales.getLast().exito());
        assertEquals(2, repo.count());
    }

    @Test
    void sobreInvalidoNoConsultaLaBase() {
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.crear(List.of()));
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.crear(lote(251)));
        var cuenta = cuenta(1, "p@ejemplo.com");
        assertThrows(
                org.springframework.web.server.ResponseStatusException.class,
                () -> service.crear(List.of(cuenta, cuenta)));
        assertTrue(Sql.consultas.get().isEmpty());
    }

    @Test
    void restriccionesUnicasProtegenDosPeticionesSimultaneasYElReintentoRecuperaElId()
            throws Exception {
        encoder.barrera = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        var cuenta = cuenta(1, "persona@ejemplo.com");
        try {
            var a = pool.submit(() -> service.crear(List.of(cuenta)).getFirst());
            var b = pool.submit(() -> service.crear(List.of(cuenta)).getFirst());
            var r1 = a.get(20, TimeUnit.SECONDS);
            var r2 = b.get(20, TimeUnit.SECONDS);
            assertNotEquals(r1.exito(), r2.exito());
            encoder.barrera = null;
            var ganador = r1.exito() ? r1 : r2;
            var reintento = service.crear(List.of(cuenta)).getFirst();
            assertTrue(reintento.exito());
            assertEquals(ganador.usuarioAuthId(), reintento.usuarioAuthId());
            assertEquals(1, repo.count());
        } finally {
            encoder.barrera = null;
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }
}
