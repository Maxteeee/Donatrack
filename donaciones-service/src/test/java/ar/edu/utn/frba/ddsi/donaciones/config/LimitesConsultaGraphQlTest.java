package ar.edu.utn.frba.ddsi.donaciones.config;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.ExecutionInput;
import graphql.GraphQL;
import graphql.normalized.ExecutableNormalizedOperationFactory;
import graphql.parser.Parser;
import graphql.schema.GraphQLSchema;
import graphql.schema.idl.RuntimeWiring;
import graphql.schema.idl.SchemaGenerator;
import graphql.schema.idl.SchemaParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class LimitesConsultaGraphQlTest {
    private GraphQLSchema schema;
    private GraphQL engine;
    private final AtomicInteger resolvers = new AtomicInteger();
    private static final String TABLA =
            "items { id estado articulo nombreDonante unidadMedida fechaRegistro destacada entidadAsignada { id razonSocial } datosBienes { cantidad fechaVencimiento } } haySiguiente siguienteCursor";

    @BeforeEach
    void configurarMotorReal() {
        var tipos =
                new SchemaParser()
                        .parse(
                                new InputStreamReader(
                                        getClass()
                                                .getResourceAsStream("/graphql/deposito.graphqls"),
                                        StandardCharsets.UTF_8));
        schema =
                new SchemaGenerator()
                        .makeExecutableSchema(
                                tipos,
                                RuntimeWiring.newRuntimeWiring()
                                        .type(
                                                "Query",
                                                b ->
                                                        b.dataFetcher(
                                                                "donacionesParaGestion",
                                                                env -> {
                                                                    resolvers.incrementAndGet();
                                                                    return Map.of(
                                                                            "items",
                                                                            List.of(),
                                                                            "haySiguiente",
                                                                            false);
                                                                }))
                                        .build());
        engine =
                GraphQL.newGraphQL(schema)
                        .instrumentation(new LimitesConsultaGraphQlInstrumentation())
                        .build();
    }

    @Test
    void calculaDefaultTablaCompletaYLimitesInvalidosSinAbaratar() {
        assertCosto(
                "{donacionesParaGestion { items { id estado } haySiguiente siguienteCursor }}",
                Map.of(),
                200);
        String tabla = "{ donacionesParaGestion(limite: 50) {" + TABLA + "}}";
        assertCosto(tabla, Map.of(), 900);
        assertThat(engine.execute(tabla).getErrors()).isEmpty();
        assertThat(resolvers).hasValue(1);
        assertCosto(
                "query($n:Int!) {donacionesParaGestion(limite:$n) {" + TABLA + "}}",
                Map.of("n", 50),
                900);
        assertCosto(
                "query($n:Int=20) {donacionesParaGestion(limite:$n) { items { id estado } haySiguiente siguienteCursor }}",
                Map.of(),
                200);
        assertCosto(
                "query($n:Int) {donacionesParaGestion(limite:$n) { items { id estado } haySiguiente siguienteCursor }}",
                Map.of(),
                200);
        for (int n : new int[] {0, -1, 51, Integer.MAX_VALUE}) {
            assertCosto(
                    "query($n:Int!) {donacionesParaGestion(limite:$n) {" + TABLA + "}}",
                    Map.of("n", n),
                    900);
        }
    }

    @Test
    void umbralSeAplicaATodaLaOperacionConOSinFragmentos() {
        String debajo = consulta(50, 50, 50, 50, 49);
        String justo = consulta(50, 50, 50, 50, 50);
        String encima = consulta(40, 40, 40, 40, 40, 1);
        assertCosto(debajo, Map.of(), 998);
        assertCosto(justo, Map.of(), 1000);
        assertCosto(encima, Map.of(), 1001); // Costo saturado: el costo sin saturación sería 1002.
        assertThat(engine.execute(debajo).getErrors()).isEmpty();
        assertThat(engine.execute(justo).getErrors()).isEmpty();
        resolvers.set(0);
        assertAbortada(engine.execute(encima));
        assertThat(resolvers).hasValue(0);
        String seisCompartidos =
                "{"
                        + IntStream.range(0, 6)
                                .mapToObj(i -> "a" + i + ":donacionesParaGestion(limite:50){...F}")
                                .collect(Collectors.joining(" "))
                        + "} fragment F on PaginaDonacionesGestion {items{id}}";
        assertAbortada(engine.execute(seisCompartidos));
        assertThat(resolvers).hasValue(0);
        String cincoCompartidos =
                seisCompartidos.replace("a5:donacionesParaGestion(limite:50){...F}", "");
        assertCosto(cincoCompartidos, Map.of(), 1000);
        assertThat(engine.execute(cincoCompartidos).getErrors()).isEmpty();
        assertThat(resolvers).hasValue(5);
    }

    @Test
    void directivasFragmentosRepetidosYAliasSeCalculanPorClaveDeRespuesta() {
        String documento =
                "query($incluir:Boolean!){donacionesParaGestion(limite:50){...F ...F haySiguiente @include(if:$incluir)}} fragment F on PaginaDonacionesGestion {items{id}}";
        assertCosto(documento, Map.of("incluir", false), 200);
        assertCosto(documento, Map.of("incluir", true), 250);
        assertCosto(
                "{donacionesParaGestion(limite:50){...F a:items{id} b:items{id @skip(if:true)}}} fragment F on PaginaDonacionesGestion {items{id}}",
                Map.of(),
                350);
        assertCosto("{donacionesParaGestion @skip(if:true) {items{id}}}", Map.of(), 0);
        assertCosto("{donacionesParaGestion(limite:1){__typename}}", Map.of(), 101);
        assertCosto("{donacionesParaGestion(limite:1){items{id}}}", Map.of(), 102);
    }

    @Test
    void soloLaOperacionSeleccionadaConsumePresupuesto() {
        String documento =
                "query Permitida {donacionesParaGestion {items{id}}} query Grande "
                        + consulta(50, 50, 50, 50, 50, 50);
        assertThat(
                        engine.execute(
                                        ExecutionInput.newExecutionInput(documento)
                                                .operationName("Permitida")
                                                .build())
                                .getErrors())
                .isEmpty();
        assertThat(resolvers).hasValue(1);
        resolvers.set(0);
        assertAbortada(
                engine.execute(
                        ExecutionInput.newExecutionInput(documento)
                                .operationName("Grande")
                                .build()));
        assertThat(resolvers).hasValue(0);
    }

    @Test
    void profundidadOchoPermitidaYNueveRechazadaInclusoConFragmentoReutilizado() {
        var contador = new AtomicInteger();
        var recursivo =
                new SchemaGenerator()
                        .makeExecutableSchema(
                                new SchemaParser()
                                        .parse(
                                                "type Query { nodo: Nodo } type Nodo { siguiente: Nodo valor: String }"),
                                RuntimeWiring.newRuntimeWiring()
                                        .type(
                                                "Query",
                                                b ->
                                                        b.dataFetcher(
                                                                "nodo",
                                                                env -> {
                                                                    contador.incrementAndGet();
                                                                    return null;
                                                                }))
                                        .build());
        var motor =
                GraphQL.newGraphQL(recursivo)
                        .instrumentation(new LimitesConsultaGraphQlInstrumentation())
                        .build();
        assertThat(motor.execute(profundidad(8)).getErrors()).isEmpty();
        assertThat(contador).hasValue(1);
        contador.set(0);
        assertAbortada(motor.execute(profundidad(9)));
        String compartido =
                "{ a:nodo{...Hoja} b:nodo{"
                        + "siguiente{".repeat(7)
                        + "...Hoja"
                        + "}".repeat(7)
                        + "}} fragment Hoja on Nodo{valor}";
        assertAbortada(motor.execute(compartido));
        assertThat(contador).hasValue(0);
    }

    @Test
    void nullLiteralOVariableNoLlegaAResolver() {
        assertThat(engine.execute("{donacionesParaGestion(limite:null){items{id}}}").getErrors())
                .isNotEmpty();
        var variables = new java.util.HashMap<String, Object>();
        variables.put("n", null);
        var respuesta =
                engine.execute(
                        ExecutionInput.newExecutionInput(
                                        "query($n:Int){donacionesParaGestion(limite:$n){items{id}}}")
                                .variables(variables)
                                .build());
        assertThat(respuesta.getErrors()).hasSize(1);
        assertThat(respuesta.getErrors().getFirst().getErrorType().toString())
                .isEqualTo("ValidationError");
        assertThat(resolvers).hasValue(0);
    }

    private void assertCosto(String documento, Map<String, Object> variables, long esperado) {
        var operacion =
                ExecutableNormalizedOperationFactory
                        .createExecutableNormalizedOperationWithRawVariables(
                                schema,
                                Parser.parse(documento),
                                null,
                                graphql.execution.RawVariables.of(variables));
        long obtenido = LimitesConsultaGraphQlInstrumentation.calcularCosto(operacion);
        LoggerFactory.getLogger(getClass())
                .info("Costo esperado={} obtenido={}", esperado, obtenido);
        assertThat(obtenido).isEqualTo(esperado);
    }

    static String consulta(int... limites) {
        return "{"
                + IntStream.range(0, limites.length)
                        .mapToObj(
                                i ->
                                        "a"
                                                + i
                                                + ":donacionesParaGestion(limite:"
                                                + limites[i]
                                                + ") {items{id}}")
                        .collect(Collectors.joining(" "))
                + "}";
    }

    private static String profundidad(int profundidad) {
        return "{nodo{"
                + "siguiente{".repeat(profundidad - 2)
                + "valor"
                + "}".repeat(profundidad - 2)
                + "}}";
    }

    private static void assertAbortada(graphql.ExecutionResult resultado) {
        assertThat(resultado.getErrors()).hasSize(1);
        assertThat(resultado.isDataPresent()).isFalse();
        assertThat(resultado.getErrors().getFirst().getErrorType().toString())
                .isEqualTo("ExecutionAborted");
    }
}
