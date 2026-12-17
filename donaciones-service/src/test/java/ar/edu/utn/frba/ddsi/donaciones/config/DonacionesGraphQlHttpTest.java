package ar.edu.utn.frba.ddsi.donaciones.config;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonacionesGraphQlController;
import ar.edu.utn.frba.ddsi.donaciones.converters.EstadoDonacionAttributeConverter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Deposito;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.services.ConsultaDonacionesDepositoService.Pagina;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatcher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.graphql.autoconfigure.GraphQlAutoConfiguration;
import org.springframework.boot.graphql.autoconfigure.servlet.GraphQlWebMvcAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.MediaTypes;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import reactor.core.publisher.Mono;
import tools.jackson.databind.ObjectMapper;

@WebMvcTest(
        properties = {
            "app.jwt.secret=" + DonacionesGraphQlHttpTest.SECRETO,
            "app.auth.internal-token=" + DonacionesGraphQlHttpTest.TOKEN_INTERNO
        })
@ContextConfiguration(classes = {DonacionesGraphQlController.class, SecurityConfig.class})
@Import({DonacionesGraphQlHttpTest.RespuestaControlada.class, GraphQlCostosConfig.class})
@ImportAutoConfiguration({
    GraphQlAutoConfiguration.class,
    GraphQlWebMvcAutoConfiguration.class,
    SecurityFilterAutoConfiguration.class
})
class DonacionesGraphQlHttpTest {
    static final String SECRETO = "donaciones-graphql-test-secreto-suficientemente-largo";
    static final String TOKEN_INTERNO = "token-interno-de-prueba";
    private static final String ADMINISTRADOR = "ADMINISTRADOR";
    private static final String CONSULTA = "{ donacionesParaGestion { items { id estado } } }";
    private static final long PRIMER_ID = 9_007_199_254_740_993L;

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private ConsultaDonacionesDepositoService consulta;
    @MockitoSpyBean private DonacionesGraphQlController resolver;
    @Autowired private CompletableFuture<Void> liberarRespuesta;

    @Test
    void administradorConBearerRecibe200DespuesDelDespachoAsincrono() throws Exception {
        when(consulta.consultar(null, 20, null))
                .thenReturn(new Pagina(List.of(donacion(PRIMER_ID)), false, null));

        var inicial =
                mockMvc.perform(
                                comoAdmin(CONSULTA)
                                        .content(
                                                objectMapper.writeValueAsString(
                                                        Map.of(
                                                                "query",
                                                                "query PruebaAsync " + CONSULTA,
                                                                "operationName",
                                                                "PruebaAsync"))))
                        .andExpect(request().asyncStarted())
                        .andReturn();
        liberarRespuesta.complete(null);
        inicial.getAsyncResult(5000);
        verify(consulta).consultar(null, 20, null);

        mockMvc.perform(asyncDispatch(inicial))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donacionesParaGestion.items[0].id").isString())
                .andExpect(
                        jsonPath("$.data.donacionesParaGestion.items[0].id")
                                .value(Long.toString(PRIMER_ID)))
                .andExpect(
                        jsonPath("$.data.donacionesParaGestion.items[0].estado").value("DEPOSITO"))
                .andExpect(result -> assertNull(result.getRequest().getSession(false)));

        mockMvc.perform(operacion(CONSULTA))
                .andExpect(status().isUnauthorized())
                .andExpect(
                        result ->
                                assertFalse(
                                        new RequestAttributeSecurityContextRepository()
                                                .containsContext(result.getRequest())));
        verify(consulta).consultar(null, 20, null);
    }

    @Test
    void variablesTipadasPermitenElLimiteMaximoYUnaPaginaVacia() throws Exception {
        when(consulta.consultar(null, 50, Long.MAX_VALUE))
                .thenReturn(new Pagina(List.of(), false, null));
        String documento =
                "query Pagina($limite: Int!, $cursor: ID) { donacionesParaGestion(limite: $limite, despuesDe: $cursor) { items { id } haySiguiente siguienteCursor } }";
        ResultActions inicial =
                mockMvc.perform(
                        comoAdmin(documento)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of(
                                                        "query",
                                                        documento,
                                                        "variables",
                                                        Map.of(
                                                                "limite",
                                                                50,
                                                                "cursor",
                                                                Long.toString(Long.MAX_VALUE))))));
        completar(inicial)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donacionesParaGestion.items").isEmpty())
                .andExpect(jsonPath("$.data.donacionesParaGestion.haySiguiente").value(false));
        verify(consulta).consultar(null, 50, Long.MAX_VALUE);
    }

    @Test
    void seleccionaCamposYContinuaPorElCursorDeLaPagina() throws Exception {
        var pagina =
                new Pagina(
                        List.of(donacion(PRIMER_ID), donacion(PRIMER_ID + 1)), true, PRIMER_ID + 1);
        when(consulta.consultar(null, 2, null)).thenReturn(pagina);
        when(consulta.consultar(null, 2, PRIMER_ID + 1))
                .thenReturn(new Pagina(List.of(donacion(PRIMER_ID + 2)), false, null));
        String cadenaCursor = Long.toString(PRIMER_ID + 1);
        String prefijo = "$.data.donacionesParaGestion";

        ejecutarComoAdmin(
                        "{ donacionesParaGestion(limite: 2) { items { id estado } haySiguiente siguienteCursor } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath(prefijo + ".items[0].id").value(Long.toString(PRIMER_ID)))
                .andExpect(jsonPath(prefijo + ".items[1].id").value(cadenaCursor))
                .andExpect(jsonPath(prefijo + ".items[0].articulo").doesNotHaveJsonPath())
                .andExpect(jsonPath(prefijo + ".haySiguiente").value(true))
                .andExpect(jsonPath(prefijo + ".siguienteCursor").isString())
                .andExpect(jsonPath(prefijo + ".siguienteCursor").value(cadenaCursor));
        ejecutarComoAdmin("{ donacionesParaGestion(limite: 2) { items { id estado articulo } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath(prefijo + ".items[0].id").value(Long.toString(PRIMER_ID)))
                .andExpect(jsonPath(prefijo + ".items[1].id").value(cadenaCursor))
                .andExpect(jsonPath(prefijo + ".items[0].articulo").value("Arroz"));
        ejecutarComoAdmin(
                        "{ donacionesParaGestion(limite: 2, despuesDe: \""
                                + cadenaCursor
                                + "\") { items { id } haySiguiente siguienteCursor } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath(prefijo + ".items.length()").value(1))
                .andExpect(jsonPath(prefijo + ".items[0].id").value(Long.toString(PRIMER_ID + 2)))
                .andExpect(jsonPath(prefijo + ".haySiguiente").value(false))
                .andExpect(jsonPath(prefijo + ".siguienteCursor").hasJsonPath())
                .andExpect(jsonPath(prefijo + ".siguienteCursor").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "limite: 0",
                "limite: 51",
                "despuesDe: \"\"",
                "despuesDe: \"0\"",
                "despuesDe: \"-1\"",
                "despuesDe: \"+1\"",
                "despuesDe: \"abc\"",
                "despuesDe: \"9223372036854775808\""
            })
    void argumentosInvalidosDevuelvenErrorGraphQlAntesDeConsultar(String argumento)
            throws Exception {
        ejecutarComoAdmin("{ donacionesParaGestion(" + argumento + ") { items { id } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"));
        verifyNoInteractions(consulta);
    }

    @Test
    void limiteNullExplicitoFallaEnLaValidacionDelEsquema() throws Exception {
        ejecutarComoAdmin("{ donacionesParaGestion(limite: null) { items { id } } }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").isString());
        verifyNoInteractions(consulta);
    }

    @Test
    void solicitudesSinAccessTokenValidoReciben401AntesDeConsultar() throws Exception {
        mockMvc.perform(operacion(CONSULTA)).andExpect(status().isUnauthorized());
        mockMvc.perform(
                        operacion(CONSULTA)
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO))
                .andExpect(status().isUnauthorized());
        String firmaAjena =
                jwt(
                        "otro-secreto-de-prueba-suficientemente-largo",
                        ADMINISTRADOR,
                        Instant.now().plusSeconds(60),
                        "access");
        String expirado = jwt(SECRETO, ADMINISTRADOR, Instant.now().minusSeconds(60), "access");
        String refresh = jwt(SECRETO, ADMINISTRADOR, Instant.now().plusSeconds(60), "refresh");
        for (String token : List.of(firmaAjena, expirado, refresh)) {
            mockMvc.perform(
                            operacion(CONSULTA)
                                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isUnauthorized());
        }
        verifyNoInteractions(consulta);
    }

    @Test
    void jwtSinRolAdminOEnLaUrlRecibe403AntesDeConsultar() throws Exception {
        mockMvc.perform(
                        operacion(CONSULTA)
                                .header(
                                        HttpHeaders.AUTHORIZATION,
                                        "Bearer " + accessToken("DONANTE_HUMANO")))
                .andExpect(status().isForbidden());
        mockMvc.perform(operacion(CONSULTA).queryParam("token", accessToken(ADMINISTRADOR)))
                .andExpect(status().isForbidden());
        verifyNoInteractions(consulta);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "",
                "(filtro: null)",
                "(filtro: {})",
                "(filtro: {estado: null, entidadAsignadaId: null, registradaDesde: null, registradaHasta: null, fechaVencimiento: null})"
            })
    void filtrosAusentesEquivalenASinFiltro(String argumentos) throws Exception {
        when(consulta.consultar(null, 20, null)).thenReturn(new Pagina(List.of(), false, null));
        ejecutarComoAdmin("{ donacionesParaGestion" + argumentos + " { items { id } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist());
        verify(consulta).consultar(null, 20, null);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "DEPOSITO",
                "ASIGNADA",
                "LISTA_PARA_ENTREGAR",
                "EN_TRASLADO",
                "ENTREGADA",
                "ENTREGA_FALLIDA",
                "VENCIDA"
            })
    void convierteLosSieteEstadosSinOtroMapeo(String codigo) throws Exception {
        var convertidor = new EstadoDonacionAttributeConverter();
        when(consulta.consultar(
                        argThat(
                                f ->
                                        f != null
                                                && codigo.equals(
                                                        convertidor.convertToDatabaseColumn(
                                                                f.estado()))),
                        eq(20),
                        isNull()))
                .thenReturn(
                        new Pagina(
                                List.of(
                                        new Donacion(
                                                PRIMER_ID,
                                                codigo,
                                                LocalDate.of(2026, 11, 19),
                                                false,
                                                "Arroz",
                                                UnidadMedida.KILOGRAMOS,
                                                null)),
                                false,
                                null));
        ejecutarComoAdmin(
                        "{ donacionesParaGestion(filtro: {estado: "
                                + codigo
                                + "}) { items { estado } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(jsonPath("$.data.donacionesParaGestion.items[0].estado").value(codigo));
        verify(consulta)
                .consultar(
                        argThat(
                                f ->
                                        f != null
                                                && codigo.equals(
                                                        convertidor.convertToDatabaseColumn(
                                                                f.estado()))),
                        eq(20),
                        isNull());
    }

    @Test
    void combinaFiltrosPorVariablesYLosConservaAlContinuar() throws Exception {
        var esperado =
                new ConsultaDonacionesDepositoService.Filtro(
                        null,
                        Long.MAX_VALUE,
                        LocalDate.of(2024, 2, 29),
                        LocalDate.of(2026, 11, 20),
                        LocalDate.of(2026, 12, 15));
        ArgumentMatcher<ConsultaDonacionesDepositoService.Filtro> coincide =
                filtro ->
                        filtro != null
                                && filtro.estado() instanceof Deposito
                                && esperado.equals(
                                        new ConsultaDonacionesDepositoService.Filtro(
                                                null,
                                                filtro.entidadAsignadaId(),
                                                filtro.registradaDesde(),
                                                filtro.registradaHasta(),
                                                filtro.fechaVencimiento()));
        when(consulta.consultar(argThat(coincide), eq(2), isNull()))
                .thenReturn(new Pagina(List.of(donacion(PRIMER_ID)), true, PRIMER_ID));
        when(consulta.consultar(argThat(coincide), eq(2), eq(PRIMER_ID)))
                .thenReturn(new Pagina(List.of(), false, null));
        String documento =
                "query($f: FiltroDonacionesGestion, $c: ID) { donacionesParaGestion(filtro: $f, limite: 2, despuesDe: $c) { items { id } haySiguiente siguienteCursor } }";
        var filtro =
                Map.of(
                        "estado",
                        "DEPOSITO",
                        "entidadAsignadaId",
                        Long.toString(Long.MAX_VALUE),
                        "registradaDesde",
                        "2024-02-29",
                        "registradaHasta",
                        "2026-11-20",
                        "fechaVencimiento",
                        "2026-12-15");
        for (var variables :
                List.of(Map.of("f", filtro), Map.of("f", filtro, "c", Long.toString(PRIMER_ID)))) {
            completar(
                            mockMvc.perform(
                                    comoAdmin(documento)
                                            .content(
                                                    objectMapper.writeValueAsString(
                                                            Map.of(
                                                                    "query",
                                                                    documento,
                                                                    "variables",
                                                                    variables)))))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.errors").doesNotExist());
        }
        verify(consulta).consultar(argThat(coincide), eq(2), isNull());
        verify(consulta).consultar(argThat(coincide), eq(2), eq(PRIMER_ID));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "registradaDesde: \"2026-02-29\"",
                "registradaHasta: \"2026-11-31\"",
                "fechaVencimiento: \"2026-13-01\"",
                "registradaDesde: \"20/11/2026\"",
                "registradaDesde: \"2026-1-01\"",
                "registradaHasta: \" 2026-11-20\"",
                "fechaVencimiento: \"2026-11-20T00:00:00\"",
                "registradaDesde: \"\"",
                "registradaDesde: \"2026-11-21\", registradaHasta: \"2026-11-20\"",
                "entidadAsignadaId: \"0\"",
                "entidadAsignadaId: \"-1\"",
                "entidadAsignadaId: \"+1\"",
                "entidadAsignadaId: \" 1\"",
                "entidadAsignadaId: \"abc\"",
                "entidadAsignadaId: \"\"",
                "entidadAsignadaId: \"9223372036854775808\""
            })
    void filtroInvalidoSeRechazaAntesDelServicio(String campos) throws Exception {
        ejecutarComoAdmin("{ donacionesParaGestion(filtro: {" + campos + "}) { items { id } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors[0].extensions.classification").value("BAD_REQUEST"));
        verifyNoInteractions(consulta);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "estado: HISTORICO",
                "estado: \"Deposito\"",
                "registradaDesde: 2026",
                "entidadAsignadaId: true",
                "otro: 1"
            })
    void esquemaRechazaFiltrosIncorrectosAntesDelServicio(String campos) throws Exception {
        ejecutarComoAdmin("{ donacionesParaGestion(filtro: {" + campos + "}) { items { id } } }")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].message").isString());
        verifyNoInteractions(consulta);
    }

    @Test
    void camposNuevosSerializanIdsFechasYNullYResuelvenLotesPorOrigen() throws Exception {
        var primero =
                new Donacion(
                        PRIMER_ID,
                        "DEPOSITO",
                        LocalDate.of(2026, 11, 20),
                        true,
                        "Arroz",
                        UnidadMedida.KILOGRAMOS,
                        new ConsultaDonacionesDepositoService.EntidadAsignada(
                                PRIMER_ID + 10, "Comedor"));
        var segundo = donacion(PRIMER_ID + 1);
        when(consulta.consultar(null, 20, null))
                .thenReturn(new Pagina(List.of(primero, segundo), false, null));
        when(consulta.consultarDatosBienes(List.of(PRIMER_ID, PRIMER_ID + 1)))
                .thenReturn(
                        Map.of(
                                PRIMER_ID + 1,
                                new ConsultaDonacionesDepositoService.DatosBienesGestion(
                                        null, null),
                                PRIMER_ID,
                                new ConsultaDonacionesDepositoService.DatosBienesGestion(
                                        3.75, LocalDate.of(2026, 12, 15))));
        var nombres = new java.util.LinkedHashMap<Long, String>();
        nombres.put(PRIMER_ID + 1, null);
        nombres.put(PRIMER_ID, "Donante");
        when(consulta.consultarNombresDonantes(List.of(PRIMER_ID, PRIMER_ID + 1)))
                .thenReturn(nombres);
        String prefijo = "$.data.donacionesParaGestion.items";
        ejecutarComoAdmin(
                        "{ donacionesParaGestion { items { id nombreDonante fechaRegistro unidadMedida destacada entidadAsignada { id razonSocial } datosBienes { cantidad fechaVencimiento } repetidos: datosBienes { cantidad } } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(
                        jsonPath(prefijo + "[0].entidadAsignada.id")
                                .value(Long.toString(PRIMER_ID + 10)))
                .andExpect(jsonPath(prefijo + "[0].fechaRegistro").value("2026-11-20"))
                .andExpect(jsonPath(prefijo + "[0].unidadMedida").value("KILOGRAMOS"))
                .andExpect(jsonPath(prefijo + "[0].destacada").value(true))
                .andExpect(jsonPath(prefijo + "[0].nombreDonante").value("Donante"))
                .andExpect(jsonPath(prefijo + "[0].datosBienes.cantidad").value(3.75))
                .andExpect(
                        jsonPath(prefijo + "[0].datosBienes.fechaVencimiento").value("2026-12-15"))
                .andExpect(jsonPath(prefijo + "[0].repetidos.cantidad").value(3.75))
                .andExpect(
                        jsonPath(prefijo + "[1].datosBienes.cantidad")
                                .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(
                        jsonPath(prefijo + "[1].datosBienes.fechaVencimiento")
                                .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(
                        jsonPath(prefijo + "[1].nombreDonante")
                                .value(org.hamcrest.Matchers.nullValue()))
                .andExpect(
                        jsonPath(prefijo + "[1].entidadAsignada")
                                .value(org.hamcrest.Matchers.nullValue()));
        verify(consulta).consultarDatosBienes(List.of(PRIMER_ID, PRIMER_ID + 1));
        verify(consulta).consultarNombresDonantes(List.of(PRIMER_ID, PRIMER_ID + 1));
    }

    @Test
    void camposOmitidosOPorDirectivaNoActivanLotes() throws Exception {
        when(consulta.consultar(null, 20, null))
                .thenReturn(new Pagina(List.of(donacion(PRIMER_ID)), false, null));
        ejecutarComoAdmin(
                        "{ donacionesParaGestion { items { id datosBienes @skip(if: true) { cantidad } nombreDonante @include(if: false) } } }")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist())
                .andExpect(
                        jsonPath("$.data.donacionesParaGestion.items[0].datosBienes")
                                .doesNotHaveJsonPath());
        verify(consulta, never()).consultarDatosBienes(any());
        verify(consulta, never()).consultarNombresDonantes(any());
    }

    @Test
    void presupuestoSeRechazaAntesDelResolverYServicioConAmbosFormatosHttp() throws Exception {
        String compartido =
                "{"
                        + java.util.stream.IntStream.range(0, 6)
                                .mapToObj(i -> "a" + i + ":donacionesParaGestion(limite:50){...F}")
                                .collect(java.util.stream.Collectors.joining(" "))
                        + "} fragment F on PaginaDonacionesGestion {items{id}}";
        for (String documento :
                List.of(LimitesConsultaGraphQlTest.consulta(40, 40, 40, 40, 40, 1), compartido)) {
            for (var formato :
                    List.of(MediaTypes.APPLICATION_GRAPHQL_RESPONSE, MediaType.APPLICATION_JSON)) {
                completar(mockMvc.perform(comoAdmin(documento).accept(formato)))
                        .andExpect(
                                status().is(formato.equals(MediaType.APPLICATION_JSON) ? 200 : 400))
                        .andExpect(jsonPath("$.data").doesNotHaveJsonPath())
                        .andExpect(
                                jsonPath("$.errors[0].extensions.classification")
                                        .value("ExecutionAborted"))
                        .andExpect(
                                jsonPath("$.errors[0].message")
                                        .value("La consulta supera la complejidad máxima de 1000"));
            }
        }
        verifyNoInteractions(resolver, consulta);
    }

    @Test
    void presupuestoExactoPermiteLosCincoAlias() throws Exception {
        when(consulta.consultar(null, 50, null)).thenReturn(new Pagina(List.of(), false, null));
        ejecutarComoAdmin(LimitesConsultaGraphQlTest.consulta(50, 50, 50, 50, 50))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.errors").doesNotExist());
        verify(consulta, times(5)).consultar(null, 50, null);
    }

    @Test
    void muchosLimitesNegativosNoAbaratanElCostoNiEjecutanResolutores() throws Exception {
        ejecutarComoAdmin(LimitesConsultaGraphQlTest.consulta(-1, -1, -1, -1, -1, -1))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.errors[0].extensions.classification")
                                .value("ExecutionAborted"));
        verifyNoInteractions(resolver, consulta);
    }

    @Test
    void variableNullableNullSeDevuelveComoErrorDeValidacionAntesDelResolver() throws Exception {
        var variables = new java.util.HashMap<String, Object>();
        variables.put("n", null);
        String documento = "query($n:Int){donacionesParaGestion(limite:$n){items{id}}}";
        completar(
                        mockMvc.perform(
                                comoAdmin(documento)
                                        .content(
                                                objectMapper.writeValueAsString(
                                                        Map.of(
                                                                "query",
                                                                documento,
                                                                "variables",
                                                                variables)))))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.errors[0].extensions.classification").value("ValidationError"));
        verifyNoInteractions(resolver, consulta);
    }

    private ResultActions ejecutarComoAdmin(String documento) throws Exception {
        ResultActions inicial = mockMvc.perform(comoAdmin(documento));
        return completar(inicial);
    }

    private ResultActions completar(ResultActions inicial) throws Exception {
        if (inicial.andReturn().getRequest().isAsyncStarted()) {
            return mockMvc.perform(asyncDispatch(inicial.andReturn()));
        }
        return inicial;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class RespuestaControlada {
        @Bean
        CompletableFuture<Void> liberarRespuesta() {
            return new CompletableFuture<>();
        }

        @Bean
        WebGraphQlInterceptor respuestaAsync(CompletableFuture<Void> liberarRespuesta) {
            return (request, chain) -> {
                if ("PruebaAsync".equals(request.getOperationName())) {
                    return chain.next(request)
                            .delayUntil(response -> Mono.fromFuture(liberarRespuesta));
                }
                return chain.next(request);
            };
        }
    }

    private MockHttpServletRequestBuilder comoAdmin(String documento) {
        return operacion(documento)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken(ADMINISTRADOR));
    }

    private MockHttpServletRequestBuilder operacion(String documento) {
        return post("/graphql")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaTypes.APPLICATION_GRAPHQL_RESPONSE)
                .content(objectMapper.writeValueAsString(Map.of("query", documento)));
    }

    private static String accessToken(String rol) {
        return jwt(SECRETO, rol, Instant.now().plusSeconds(60), "access");
    }

    private static String jwt(String secreto, String rol, Instant expiracion, String tipo) {
        return Jwts.builder()
                .subject("1")
                .claim("rol", rol)
                .claim("type", tipo)
                .expiration(Date.from(expiracion))
                .signWith(Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    private static Donacion donacion(long id) {
        return new Donacion(
                id,
                "DEPOSITO",
                LocalDate.of(2026, 11, 19),
                false,
                "Arroz",
                UnidadMedida.KILOGRAMOS,
                null);
    }
}
