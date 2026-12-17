package ar.edu.utn.frba.ddsi.frontend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/** Verifica el transporte HTTP real de los clientes de producción, sin servicios ni bases. */
class WebConfigTest {
    private static final String CUERPO =
            "{\"evento\":\"ASIGNAR\",\"necesidadId\":4,\"entidadId\":2}";
    private static final String RUTA = "/donaciones-segmentadas/3/estado";

    private final BlockingQueue<Peticion> peticiones = new LinkedBlockingQueue<>();
    private HttpServer servidor;
    private String baseUrl;
    private MockHttpServletRequest sesionWeb;
    private MockHttpServletResponse respuestaWeb;
    private int estadoGraphQl = 200;
    private boolean refreshFalla;

    @BeforeEach
    void preparar() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        servidor.createContext("/", this::responder);
        servidor.start();
        baseUrl = "http://127.0.0.1:" + servidor.getAddress().getPort();
        sesionWeb = new MockHttpServletRequest();
        sesionWeb.setRemoteAddr("203.0.113.7");
        respuestaWeb = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(sesionWeb, respuestaWeb));
    }

    @AfterEach
    void cerrar() {
        RequestContextHolder.resetRequestAttributes();
        if (servidor != null) {
            servidor.stop(0);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"donaciones", "notificaciones", "incentivos", "logistica"})
    void enviaPatchConCuerpoYTokenDeSesionUsandoElTransporteReal(String backend) throws Exception {
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vigente");

        var respuesta =
                cliente(backend)
                        .patch()
                        .uri(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(CUERPO)
                        .retrieve()
                        .toBodilessEntity();

        assertEquals(204, respuesta.getStatusCode().value());
        comprobarPatch(siguientePeticion(), "vigente");
        assertTrue(peticiones.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"donaciones", "notificaciones", "incentivos", "logistica"})
    void renuevaAnte401YReintentaElPatchConElMismoCuerpo(String backend) throws Exception {
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vencido");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");

        var respuesta =
                cliente(backend)
                        .patch()
                        .uri(RUTA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(CUERPO)
                        .retrieve()
                        .toBodilessEntity();

        assertEquals(204, respuesta.getStatusCode().value());
        comprobarPatch(siguientePeticion(), "vencido");
        Peticion renovacion = siguientePeticion();
        assertEquals("POST", renovacion.metodo());
        assertEquals("/auth/refresh", renovacion.ruta());
        assertEquals("203.0.113.7", renovacion.forwardedFor());
        assertEquals("{\"refreshToken\":\"refresh-anterior\"}", renovacion.cuerpo());
        comprobarPatch(siguientePeticion(), "renovado");
        assertEquals(
                "renovado", sesionWeb.getSession().getAttribute(SessionConstants.ACCESS_TOKEN));
        assertEquals(
                "refresh-nuevo",
                sesionWeb.getSession().getAttribute(SessionConstants.REFRESH_TOKEN));
        assertTrue(peticiones.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"donaciones", "notificaciones", "incentivos", "logistica"})
    void noRenuevaAnte429(String backend) throws Exception {
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vigente");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");

        HttpClientErrorException error =
                assertThrows(
                        HttpClientErrorException.class,
                        () -> cliente(backend).get().uri("/limite").retrieve().toBodilessEntity());

        assertEquals(429, error.getStatusCode().value());
        Peticion peticion = siguientePeticion();
        assertEquals("/limite", peticion.ruta());
        assertEquals("203.0.113.7", peticion.forwardedFor());
        assertTrue(peticiones.isEmpty());
    }

    private RestClient cliente(String backend) {
        WebConfig config = new WebConfig();
        RestClient auth = config.authBackendRestClient(baseUrl);
        return switch (backend) {
            case "donaciones" -> config.donacionesBackendRestClient(baseUrl, auth);
            case "notificaciones" -> config.notificacionesBackendRestClient(baseUrl, auth);
            case "incentivos" -> config.incentivosBackendRestClient(baseUrl, auth);
            case "logistica" -> config.logisticaBackendRestClient(baseUrl, auth);
            default -> throw new IllegalArgumentException(backend);
        };
    }

    @Test
    void graphqlRenuevaYRepiteExactamenteElMismoDocumentoYVariables() throws Exception {
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vencido");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");
        var pagina =
                new DonacionesRestClient(cliente("donaciones"), "")
                        .obtenerDonacionesEnDeposito(
                                "Entregada",
                                java.time.LocalDate.of(2026, 12, 15),
                                "9007199254740993");
        assertTrue(pagina.items().isEmpty());
        var inicial = siguientePeticion();
        var refresh = siguientePeticion();
        var repetida = siguientePeticion();
        assertEquals("POST", inicial.metodo());
        assertEquals("/graphql", inicial.ruta());
        assertEquals("Bearer vencido", inicial.autorizacion());
        assertEquals("/auth/refresh", refresh.ruta());
        assertEquals("POST", repetida.metodo());
        assertEquals(inicial.ruta(), repetida.ruta());
        assertEquals(inicial.cuerpo(), repetida.cuerpo());
        assertEquals("Bearer renovado", repetida.autorizacion());
        assertEquals("203.0.113.7", inicial.forwardedFor());
        assertEquals(inicial.forwardedFor(), repetida.forwardedFor());
        assertEquals(
                "refresh-nuevo",
                sesionWeb.getSession().getAttribute(SessionConstants.REFRESH_TOKEN));
        assertTrue(peticiones.isEmpty());
    }

    @ParameterizedTest
    @ValueSource(ints = {403, 429})
    void graphqlNoRenuevaAnteRechazoDePermisosOCuota(int status) throws Exception {
        estadoGraphQl = status;
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vigente");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");
        var error =
                assertThrows(
                        HttpClientErrorException.class,
                        () ->
                                new DonacionesRestClient(cliente("donaciones"), "")
                                        .obtenerDonacionesEnDeposito(null, null, null));
        assertEquals(status, error.getStatusCode().value());
        assertEquals("/graphql", siguientePeticion().ruta());
        assertTrue(peticiones.isEmpty());
    }

    @Test
    void graphqlConRefreshFallidoInvalidaSesionYRedirigeSinRepetir() throws Exception {
        refreshFalla = true;
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vencido");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");
        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () ->
                        new DonacionesRestClient(cliente("donaciones"), "")
                                .obtenerDonacionesEnDeposito(null, null, null));
        assertEquals("/graphql", siguientePeticion().ruta());
        assertEquals("/auth/refresh", siguientePeticion().ruta());
        assertEquals(null, sesionWeb.getSession(false));
        assertEquals("/login?motivo=SESION_VENCIDA", respuestaWeb.getRedirectedUrl());
        assertTrue(peticiones.isEmpty());
    }

    @Test
    void graphqlNoReintentaMasDeUnaVezSiElTokenRenovadoTambienRecibe401() throws Exception {
        estadoGraphQl = 401;
        sesionWeb.getSession().setAttribute(SessionConstants.ACCESS_TOKEN, "vencido");
        sesionWeb.getSession().setAttribute(SessionConstants.REFRESH_TOKEN, "refresh-anterior");
        assertThrows(
                HttpClientErrorException.Unauthorized.class,
                () ->
                        new DonacionesRestClient(cliente("donaciones"), "")
                                .obtenerDonacionesEnDeposito(null, null, null));
        siguientePeticion();
        siguientePeticion();
        siguientePeticion();
        assertTrue(peticiones.isEmpty());
    }

    private void responder(HttpExchange intercambio) throws IOException {
        try {
            String autorizacion = intercambio.getRequestHeaders().getFirst("Authorization");
            String forwardedFor = intercambio.getRequestHeaders().getFirst("X-Forwarded-For");
            peticiones.add(
                    new Peticion(
                            intercambio.getRequestMethod(),
                            intercambio.getRequestURI().getPath(),
                            autorizacion,
                            forwardedFor,
                            new String(
                                    intercambio.getRequestBody().readAllBytes(),
                                    StandardCharsets.UTF_8)));
            if ("/limite".equals(intercambio.getRequestURI().getPath())) {
                intercambio.sendResponseHeaders(429, -1);
            } else if ("/auth/refresh".equals(intercambio.getRequestURI().getPath())) {
                if (refreshFalla) {
                    intercambio.sendResponseHeaders(401, -1);
                    return;
                }
                byte[] respuesta =
                        "{\"accessToken\":\"renovado\",\"refreshToken\":\"refresh-nuevo\"}"
                                .getBytes(StandardCharsets.UTF_8);
                intercambio.getResponseHeaders().set("Content-Type", "application/json");
                intercambio.sendResponseHeaders(200, respuesta.length);
                intercambio.getResponseBody().write(respuesta);
            } else if ("/graphql".equals(intercambio.getRequestURI().getPath())) {
                int status = "Bearer vencido".equals(autorizacion) ? 401 : estadoGraphQl;
                byte[] respuesta =
                        "{\"data\":{\"donacionesParaGestion\":{\"items\":[],\"haySiguiente\":false,\"siguienteCursor\":null}}}"
                                .getBytes(StandardCharsets.UTF_8);
                intercambio
                        .getResponseHeaders()
                        .set("Content-Type", "application/graphql-response+json");
                intercambio.sendResponseHeaders(status, respuesta.length);
                intercambio.getResponseBody().write(respuesta);
            } else {
                intercambio.sendResponseHeaders(
                        "Bearer vencido".equals(autorizacion) ? 401 : 204, -1);
            }
        } finally {
            intercambio.close();
        }
    }

    private Peticion siguientePeticion() throws InterruptedException {
        Peticion peticion = peticiones.poll(2, TimeUnit.SECONDS);
        assertNotNull(peticion, "El servidor local debe recibir la petición HTTP");
        return peticion;
    }

    private void comprobarPatch(Peticion peticion, String token) {
        assertEquals("PATCH", peticion.metodo());
        assertEquals(RUTA, peticion.ruta());
        assertEquals("Bearer " + token, peticion.autorizacion());
        assertEquals("203.0.113.7", peticion.forwardedFor());
        assertEquals(CUERPO, peticion.cuerpo());
    }

    private record Peticion(
            String metodo, String ruta, String autorizacion, String forwardedFor, String cuerpo) {}
}
