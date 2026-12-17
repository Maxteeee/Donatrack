package ar.edu.utn.frba.ddsi.donaciones.config;

import static org.assertj.core.api.Assertions.assertThat;

import graphql.GraphQL;
import graphql.analysis.FieldComplexityCalculator;
import graphql.analysis.MaxQueryComplexityInstrumentation;
import graphql.analysis.QueryComplexityCalculator;
import graphql.execution.CoercedVariables;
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
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

class ComparacionCostosGraphQlTest {
    @Test
    void comparaSeisAliasConFragmentoCompartidoYSeleccionDirecta() {
        var llamadas = new AtomicInteger();
        GraphQLSchema schema =
                new SchemaGenerator()
                        .makeExecutableSchema(
                                new SchemaParser()
                                        .parse(
                                                new InputStreamReader(
                                                        getClass()
                                                                .getResourceAsStream(
                                                                        "/graphql/deposito.graphqls"),
                                                        StandardCharsets.UTF_8)),
                                RuntimeWiring.newRuntimeWiring()
                                        .type(
                                                "Query",
                                                b ->
                                                        b.dataFetcher(
                                                                "donacionesParaGestion",
                                                                env -> {
                                                                    llamadas.incrementAndGet();
                                                                    return Map.of(
                                                                            "items",
                                                                            List.of(
                                                                                    Map.of(
                                                                                            "id",
                                                                                            "1")));
                                                                }))
                                        .build());
        FieldComplexityCalculator formula =
                (env, hijos) ->
                        env.getFieldDefinition().getName().equals("donacionesParaGestion")
                                ? 100
                                        + ((Integer) env.getArguments().get("limite"))
                                                * Math.max(1, hijos)
                                : 1 + hijos;
        String directa = "{" + alias("items { id }") + "}";
        String fragmentos =
                "{"
                        + alias("...Fila")
                        + "} fragment Fila on PaginaDonacionesGestion { items { id } }";
        int costoDirecta = costo(schema, directa, formula);
        int costoFragmentos = costo(schema, fragmentos, formula);
        var normalizada =
                ExecutableNormalizedOperationFactory.createExecutableNormalizedOperation(
                        schema, Parser.parse(fragmentos), null, CoercedVariables.emptyVariables());
        assertThat(normalizada.getTopLevelFields()).hasSize(6);
        assertThat(normalizada.getTopLevelFields())
                .allSatisfy(
                        raiz -> {
                            assertThat(raiz.getChildren()).hasSize(1);
                            assertThat(raiz.getChildren().getFirst().getChildren()).hasSize(1);
                        });
        var engine =
                GraphQL.newGraphQL(schema)
                        .instrumentation(new MaxQueryComplexityInstrumentation(1000, formula))
                        .build();
        var rechazado = engine.execute(directa);
        assertThat(rechazado.getErrors()).hasSize(1);
        assertThat(llamadas).hasValue(0);
        var admitido = engine.execute(fragmentos);
        assertThat(admitido.getErrors()).isEmpty();
        assertThat(llamadas).hasValue(6);
        assertThat(costoDirecta).isEqualTo(1200);
        assertThat(costoFragmentos).isEqualTo(950);
        LoggerFactory.getLogger(getClass())
                .info(
                        "Comparación GraphQL Java 25: directo={} fragmentos={} costo esperado=1200 resolvers nativos={}",
                        costoDirecta,
                        costoFragmentos,
                        llamadas.get());
    }

    private static String alias(String seleccion) {
        return IntStream.range(0, 6)
                .mapToObj(
                        i -> "a" + i + ": donacionesParaGestion(limite: 50) { " + seleccion + " }")
                .collect(Collectors.joining(" "));
    }

    private static int costo(
            GraphQLSchema schema, String documento, FieldComplexityCalculator formula) {
        return QueryComplexityCalculator.newCalculator()
                .schema(schema)
                .document(Parser.parse(documento))
                .fieldComplexityCalculator(formula)
                .build()
                .calculate();
    }
}
