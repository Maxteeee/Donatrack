package ar.edu.utn.frba.ddsi.frontend;

import static ar.edu.utn.frba.ddsi.frontend.integration.DepositoGraphQlFixture.*;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.config.SessionConstants;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.json.JsonMapper;

/** MVC, seguridad, template y cliente HTTP productivos; solo el backend remoto se simula. */
@SpringBootTest
@WithMockUser(roles = "ADMINISTRADOR")
class AdminDepositoIntegracionTest {
    private static final BlockingQueue<Respuesta> RESPUESTAS = new LinkedBlockingQueue<>();
    private static final BlockingQueue<Peticion> PETICIONES = new LinkedBlockingQueue<>();
    private static final HttpServer SERVIDOR = servidor();
    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    private MockMvc mvc;
    private MockHttpSession sesion;

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registry) {
        registry.add(
                "backend.donaciones-url",
                () -> "http://127.0.0.1:" + SERVIDOR.getAddress().getPort() + "/api/donaciones");
    }

    @BeforeEach
    void preparar() {
        RESPUESTAS.clear();
        PETICIONES.clear();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Ana",
                                "Pérez",
                                "admin@example.com",
                                RolUsuario.ADMINISTRADOR,
                                null));
        sesion = new MockHttpSession();
        sesion.setAttribute(SessionConstants.ACCESS_TOKEN, "access-de-prueba");
    }

    @AfterAll
    static void cerrar() {
        SERVIDOR.stop(0);
    }

    private static HttpServer servidor() {
        try {
            var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext(
                    "/",
                    intercambio -> {
                        try {
                            PETICIONES.add(
                                    new Peticion(
                                            intercambio.getRequestMethod(),
                                            intercambio.getRequestURI().toString(),
                                            new String(
                                                    intercambio.getRequestBody().readAllBytes(),
                                                    StandardCharsets.UTF_8),
                                            intercambio
                                                    .getRequestHeaders()
                                                    .getFirst("Authorization"),
                                            intercambio
                                                    .getRequestHeaders()
                                                    .getFirst("X-Forwarded-For")));
                            var respuesta = RESPUESTAS.poll();
                            if (respuesta == null) respuesta = new Respuesta(500, "{}");
                            intercambio
                                    .getResponseHeaders()
                                    .set("Content-Type", "application/json");
                            if (respuesta.status() == 204) intercambio.sendResponseHeaders(204, -1);
                            else {
                                byte[] bytes = respuesta.cuerpo().getBytes(StandardCharsets.UTF_8);
                                intercambio.sendResponseHeaders(respuesta.status(), bytes.length);
                                intercambio.getResponseBody().write(bytes);
                            }
                        } finally {
                            intercambio.close();
                        }
                    });
            servidor.start();
            return servidor;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private Peticion siguiente() throws InterruptedException {
        var peticion = PETICIONES.poll(2, TimeUnit.SECONDS);
        assertNotNull(peticion);
        return peticion;
    }

    @Test
    void recorrePaginaFiltradaSiguienteFinalYLimpiezaPorHttpReal() throws Exception {
        RESPUESTAS.add(new Respuesta(200, veinte(1, "DEPOSITO")));
        RESPUESTAS.add(new Respuesta(200, "[]"));
        var html =
                mvc.perform(
                                get("/admin/deposito")
                                        .session(sesion)
                                        .param("estado", "Deposito")
                                        .param("fechaVencimiento", "15/12/2026"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("Sin propuesta vigente")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertTrue(
                html.contains("estado=Deposito&amp;fechaVencimiento=15/12/2026&amp;despuesDe=20"));
        var peticion = siguiente();
        assertEquals("POST", peticion.metodo());
        assertEquals("/api/donaciones/graphql", peticion.ruta());
        assertEquals("Bearer access-de-prueba", peticion.autorizacion());
        assertNotNull(peticion.ip());
        var json = JsonMapper.builder().build().readTree(peticion.cuerpo());
        assertEquals("DEPOSITO", json.at("/variables/filtro/estado").asText());
        assertEquals("2026-12-15", json.at("/variables/filtro/fechaVencimiento").asText());
        assertEquals(20, json.at("/variables/limite").asInt());
        assertTrue(json.at("/variables/despuesDe").isNull());
        assertEquals("/api/donaciones/propuestas", siguiente().ruta());

        RESPUESTAS.add(new Respuesta(200, pagina(fila(21, "DEPOSITO"), false, null)));
        RESPUESTAS.add(new Respuesta(200, "[]"));
        mvc.perform(
                        get("/admin/deposito")
                                .session(sesion)
                                .param("estado", "Deposito")
                                .param("fechaVencimiento", "15/12/2026")
                                .param("despuesDe", "20"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("DON-021")))
                .andExpect(content().string(not(containsString("rel=\"next\""))));
        json = JsonMapper.builder().build().readTree(siguiente().cuerpo());
        assertEquals("20", json.at("/variables/despuesDe").asText());
        assertEquals("DEPOSITO", json.at("/variables/filtro/estado").asText());
        assertEquals("2026-12-15", json.at("/variables/filtro/fechaVencimiento").asText());
        siguiente();

        RESPUESTAS.add(new Respuesta(200, pagina("", false, null)));
        mvc.perform(get("/admin/deposito").session(sesion))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay donaciones que coincidan")));
        json = JsonMapper.builder().build().readTree(siguiente().cuerpo());
        assertTrue(json.at("/variables/filtro").isNull());
        assertTrue(json.at("/variables/despuesDe").isNull());
        assertTrue(PETICIONES.isEmpty());
        assertTrue(RESPUESTAS.isEmpty());
    }

    @Test
    void errors200NoRenderizanNiLosDatosParcialesNiUnaListaVacia() throws Exception {
        RESPUESTAS.add(
                new Respuesta(
                        200,
                        pagina(fila(1, "DEPOSITO"), false, null)
                                .replace(
                                        "{\"data\":",
                                        "{\"errors\":[{\"message\":\"dato interno\"}],\"data\":")));
        mvc.perform(get("/admin/deposito").session(sesion))
                .andExpect(status().isBadGateway())
                .andExpect(content().string(containsString("No se pudo cargar el listado")))
                .andExpect(content().string(not(containsString("No hay donaciones que coincidan"))))
                .andExpect(content().string(not(containsString("DON-001"))))
                .andExpect(content().string(not(containsString("dato interno"))));
        siguiente();
        assertTrue(PETICIONES.isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"400,502", "403,502", "404,404", "429,429", "500,503"})
    void erroresHttpConservanElAdviceExistente(int remoto, int mvcStatus) throws Exception {
        RESPUESTAS.add(new Respuesta(remoto, "{}"));
        mvc.perform(get("/admin/deposito").session(sesion))
                .andExpect(status().is(mvcStatus))
                .andExpect(view().name("error"));
        siguiente();
        assertTrue(PETICIONES.isEmpty());
    }

    @Test
    void asignaPorRestYLaRedireccionCargaLaPrimeraPaginaFiltrada() throws Exception {
        RESPUESTAS.add(new Respuesta(204, ""));
        var resultado =
                mvc.perform(
                                post("/admin/deposito/9007199254740993/asignacion")
                                        .session(sesion)
                                        .with(csrf())
                                        .param("estado", "Deposito")
                                        .param("fechaVencimiento", "15/12/2026")
                                        .param("despuesDe", "20")
                                        .param("destino", "9007199254740994:18"))
                        .andExpect(
                                redirectedUrl(
                                        "/admin/deposito?estado=Deposito&fechaVencimiento=15%2F12%2F2026"))
                        .andExpect(
                                flash().attribute(
                                                "mensajeExito", "Donación asignada correctamente."))
                        .andReturn();
        var peticion = siguiente();
        assertEquals("PATCH", peticion.metodo());
        assertEquals(
                "/api/donaciones/donaciones-segmentadas/9007199254740993/estado", peticion.ruta());
        var json = JsonMapper.builder().build().readTree(peticion.cuerpo());
        assertEquals("ASIGNAR", json.path("evento").asText());
        assertEquals(9007199254740994L, json.path("entidadId").asLong());
        assertEquals(18, json.path("necesidadId").asInt());
        RESPUESTAS.add(new Respuesta(200, pagina("", false, null)));
        mvc.perform(
                        get(java.net.URI.create(resultado.getResponse().getRedirectedUrl()))
                                .session(sesion)
                                .flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Donación asignada correctamente.")));
        json = JsonMapper.builder().build().readTree(siguiente().cuerpo());
        assertTrue(json.at("/variables/despuesDe").isNull());
        assertEquals("DEPOSITO", json.at("/variables/filtro/estado").asText());
        assertEquals("2026-12-15", json.at("/variables/filtro/fechaVencimiento").asText());
        assertTrue(PETICIONES.isEmpty());
    }

    record Respuesta(int status, String cuerpo) {}

    record Peticion(String metodo, String ruta, String cuerpo, String autorizacion, String ip) {}
}
