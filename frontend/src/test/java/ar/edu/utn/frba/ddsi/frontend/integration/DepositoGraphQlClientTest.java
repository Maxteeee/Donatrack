package ar.edu.utn.frba.ddsi.frontend.integration;

import static ar.edu.utn.frba.ddsi.frontend.integration.DepositoGraphQlFixture.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

class DepositoGraphQlClientTest {
    private MockRestServiceServer server;
    private DonacionesRestClient client;
    private static final MediaType GRAPHQL =
            MediaType.parseMediaType("application/graphql-response+json");

    @BeforeEach
    void preparar() {
        var builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client =
                new DonacionesRestClient(
                        builder, "http://localhost/api/donaciones", "interno-no-usado");
    }

    private void respuesta(String cuerpo) {
        server.expect(requestTo("http://localhost/api/donaciones/graphql"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(header("Accept", "application/graphql-response+json, application/json"))
                .andExpect(headerDoesNotExist("X-Internal-Token"))
                .andRespond(withSuccess(cuerpo, GRAPHQL));
    }

    @ParameterizedTest
    @CsvSource({
        "Deposito,DEPOSITO",
        "Asignada,ASIGNADA",
        "ListaParaEntregar,LISTA_PARA_ENTREGAR",
        "EnTraslado,EN_TRASLADO",
        "Entregada,ENTREGADA",
        "EntregaFallida,ENTREGA_FALLIDA",
        "Vencida,VENCIDA"
    })
    void enviaDocumentoFijoVariablesYConvierteLosSieteEstados(String mvc, String graphql) {
        server.expect(requestTo("http://localhost/api/donaciones/graphql"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        request -> {
                            var body =
                                    JsonMapper.builder()
                                            .build()
                                            .readTree(
                                                    ((MockClientHttpRequest) request)
                                                            .getBodyAsString());
                            assertEquals("DepositoTabla", body.path("operationName").asText());
                            assertEquals(DepositoGraphQl.DOCUMENTO, body.path("query").asText());
                            assertEquals(graphql, body.at("/variables/filtro/estado").asText());
                            assertEquals(
                                    "2026-12-15",
                                    body.at("/variables/filtro/fechaVencimiento").asText());
                            assertEquals(20, body.at("/variables/limite").asInt());
                            assertEquals(
                                    "9007199254740993", body.at("/variables/despuesDe").asText());
                            assertFalse(body.path("query").asText().contains("2026-12-15"));
                        })
                .andRespond(
                        withSuccess(
                                pagina(fila(9007199254740994L, graphql), false, null), GRAPHQL));
        if (List.of("Deposito", "Asignada").contains(mvc)) {
            server.expect(requestTo("http://localhost/api/donaciones/propuestas"))
                    .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        }
        var pagina =
                client.obtenerDonacionesEnDeposito(
                        mvc.toLowerCase(java.util.Locale.ROOT),
                        LocalDate.of(2026, 12, 15),
                        "9007199254740993");
        assertEquals(mvc, pagina.items().getFirst().estado());
        assertEquals(9007199254740994L, pagina.items().getFirst().id());
        assertFalse(pagina.haySiguiente());
        assertNull(pagina.siguienteCursor());
        server.verify();
    }

    @Test
    void primeraPaginaVeinteYUltimaConservanContinuidad() {
        respuesta(veinte(1, "ENTREGADA"));
        respuesta(pagina(fila(21, "ENTREGADA"), false, null));
        var primera = client.obtenerDonacionesEnDeposito(null, null, null);
        assertEquals(20, primera.items().size());
        assertTrue(primera.haySiguiente());
        assertEquals("20", primera.siguienteCursor());
        var ultima = client.obtenerDonacionesEnDeposito(null, null, primera.siguienteCursor());
        assertEquals(21L, ultima.items().getFirst().id());
        assertFalse(ultima.haySiguiente());
        server.verify();
    }

    @Test
    void paginaVaciaEsValidaYSinPropuestasInclusoFueraDelConjunto() {
        server.expect(requestTo("http://localhost/api/donaciones/graphql"))
                .andExpect(
                        request -> {
                            var json =
                                    JsonMapper.builder()
                                            .build()
                                            .readTree(
                                                    ((MockClientHttpRequest) request)
                                                            .getBodyAsString());
                            assertTrue(json.at("/variables/filtro").isNull());
                            assertEquals(20, json.at("/variables/limite").asInt());
                        })
                .andRespond(withSuccess(pagina("", false, null), MediaType.APPLICATION_JSON));
        assertTrue(
                client.obtenerDonacionesEnDeposito("", null, "9223372036854775807")
                        .items()
                        .isEmpty());
        server.verify();
    }

    @Test
    void conservaNullsFechasDestacadaYEntidadConIdGrande() {
        respuesta(
                pagina(
                        fila(1, "ENTREGADA")
                                .replace("\"Ana Pérez\"", "null")
                                .replace("3.75", "null")
                                .replace("\"destacada\":false", "\"destacada\":true")
                                .replace(
                                        "\"fechaVencimiento\":null",
                                        "\"fechaVencimiento\":\"2026-12-15\"")
                                .replace(
                                        "\"entidadAsignada\":null",
                                        "\"entidadAsignada\":{\"id\":\"9007199254740993\",\"razonSocial\":\"Comedor\"}"),
                        false,
                        null));
        var fila = client.obtenerDonacionesEnDeposito(null, null, null).items().getFirst();
        assertNull(fila.cantidad());
        assertEquals("Donante no disponible", fila.donante());
        assertEquals(9007199254740993L, fila.entidadAsignadaId());
        assertEquals("Comedor", fila.entidadAsignada());
        assertTrue(fila.esDestacada());
        assertEquals(LocalDate.of(2026, 11, 20), fila.fecha());
        assertEquals(LocalDate.of(2026, 12, 15), fila.vencimiento());
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"data\":null}",
                "{\"data\":{\"donacionesParaGestion\":null}}",
                "{\"errors\":[{\"message\":\"detalle interno\"}]}",
                "{",
                "null",
                "{\"data\":{\"donacionesParaGestion\":{\"items\":[],\"siguienteCursor\":null}}}"
            })
    void rechazaRespuestasAusentesMalformadasYErrores(String cuerpo) {
        respuesta(cuerpo);
        assertThrows(
                LecturaDepositoException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, null));
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/json", "application/graphql-response+json"})
    void noAceptaDatosParcialesConErrorsAunqueHttpSea200(String mediaType) {
        server.expect(requestTo("http://localhost/api/donaciones/graphql"))
                .andRespond(
                        withSuccess(
                                pagina(fila(1, "DEPOSITO"), false, null)
                                        .replace(
                                                "{\"data\":",
                                                "{\"errors\":[{\"message\":\"fallo parcial\",\"path\":[\"donacionesParaGestion\",\"items\",0]}],\"data\":"),
                                MediaType.parseMediaType(mediaType)));
        assertThrows(
                LecturaDepositoException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, null));
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "id",
                "estado",
                "articulo",
                "nombreDonante",
                "fechaRegistro",
                "destacada",
                "datosBienes",
                "entidadAsignada",
                "cantidad",
                "fechaVencimiento"
            })
    void detectaCamposSeleccionadosAusentesAunqueSeanNullable(String campo) {
        var mapper = JsonMapper.builder().build();
        var json = mapper.readTree(pagina(fila(1, "ENTREGADA"), false, null));
        var fila =
                (tools.jackson.databind.node.ObjectNode)
                        json.at("/data/donacionesParaGestion/items/0");
        if (campo.equals("cantidad") || campo.equals("fechaVencimiento"))
            ((tools.jackson.databind.node.ObjectNode) fila.get("datosBienes")).remove(campo);
        else fila.remove(campo);
        respuesta(mapper.writeValueAsString(json));
        assertThrows(
                LecturaDepositoException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, null));
        server.verify();
    }

    @ParameterizedTest
    @CsvSource({
        "id,0",
        "id,9223372036854775808",
        "estado,NUEVO",
        "fechaRegistro,2026-02-30",
        "fechaRegistro,20/11/2026"
    })
    void rechazaValoresInvalidos(String campo, String valor) {
        var mapper = JsonMapper.builder().build();
        var json = mapper.readTree(pagina(fila(1, "ENTREGADA"), false, null));
        ((tools.jackson.databind.node.ObjectNode) json.at("/data/donacionesParaGestion/items/0"))
                .put(campo, valor);
        respuesta(mapper.writeValueAsString(json));
        assertThrows(
                LecturaDepositoException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, null));
        server.verify();
    }

    @Test
    void rechazaOrdenDuplicadosYContinuidadIncoherente() {
        for (String cuerpo :
                List.of(
                        pagina(fila(2, "ENTREGADA") + "," + fila(1, "ENTREGADA"), false, null),
                        pagina(fila(1, "ENTREGADA") + "," + fila(1, "ENTREGADA"), false, null),
                        pagina("", true, "1"),
                        pagina(fila(1, "ENTREGADA"), false, "1"),
                        veinte(1, "ENTREGADA")
                                .replace(
                                        "\"siguienteCursor\":\"20\"",
                                        "\"siguienteCursor\":\"19\""))) {
            preparar();
            respuesta(cuerpo);
            assertThrows(
                    LecturaDepositoException.class,
                    () -> client.obtenerDonacionesEnDeposito(null, null, null));
            server.verify();
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 429, 500, 503})
    void conservaErroresHttp(int status) {
        server.expect(requestTo("http://localhost/api/donaciones/graphql"))
                .andRespond(withStatus(HttpStatusCode.valueOf(status)));
        var error =
                assertThrows(
                        RestClientResponseException.class,
                        () -> client.obtenerDonacionesEnDeposito(null, null, null));
        assertEquals(status, error.getStatusCode().value());
        server.verify();
    }

    @Test
    void componePropuestasPorIdConservandoPuntajesRankingsYAusencias() {
        respuesta(pagina(fila(1, "DEPOSITO") + "," + fila(2, "ASIGNADA"), false, null));
        server.expect(requestTo("http://localhost/api/donaciones/propuestas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                [{"donacionSegmentadaId":99,"coincidenciasIds":[],"rankings":[]},
                 {"donacionSegmentadaId":2,"coincidenciasIds":[{"entidadId":8,"necesidadId":18,"puntaje":1},{"entidadId":9,"necesidadId":19,"puntaje":3}],
                  "rankings":[{"algoritmo":"Compatibilidad","entradas":[{"entidad":{"id":8,"razonSocial":"Ocho"},"necesidadId":18},{"entidad":{"id":9,"razonSocial":"Nueve"},"necesidadId":19}]}]}]
                """,
                                MediaType.APPLICATION_JSON));
        var items = client.obtenerDonacionesEnDeposito(null, null, null).items();
        assertTrue(items.getFirst().candidatos().isEmpty());
        assertEquals(9L, items.get(1).candidatos().getFirst().entidadId());
        assertEquals(19L, items.get(1).candidatos().getFirst().necesidadId());
        assertEquals("Nueve", items.get(1).candidatos().getFirst().entidad());
        assertEquals(8L, items.get(1).rankings().get("Compatibilidad").getFirst().entidadId());
        server.verify();
    }

    @Test
    void falloDePropuestasNoSeConvierteEnAusenciaDeCandidatos() {
        respuesta(pagina(fila(1, "DEPOSITO"), false, null));
        server.expect(requestTo("http://localhost/api/donaciones/propuestas"))
                .andRespond(withServerError());
        assertThrows(
                RestClientResponseException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, null));
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "0", "-1", "abc", "1&estado=Deposito", "9223372036854775808"})
    void cursorInvalidoNoConsultaBackend(String cursor) {
        assertThrows(
                IllegalArgumentException.class,
                () -> client.obtenerDonacionesEnDeposito(null, null, cursor));
        server.verify();
    }
}
