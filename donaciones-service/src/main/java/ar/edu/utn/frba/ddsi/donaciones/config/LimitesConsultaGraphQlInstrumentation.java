package ar.edu.utn.frba.ddsi.donaciones.config;

import graphql.ExecutionResult;
import graphql.GraphqlErrorBuilder;
import graphql.execution.AbortExecutionException;
import graphql.execution.NonNullableValueCoercedAsNullException;
import graphql.execution.instrumentation.InstrumentationContext;
import graphql.execution.instrumentation.InstrumentationState;
import graphql.execution.instrumentation.SimplePerformantInstrumentation;
import graphql.execution.instrumentation.parameters.InstrumentationExecuteOperationParameters;
import graphql.normalized.ExecutableNormalizedField;
import graphql.normalized.ExecutableNormalizedOperation;
import graphql.normalized.ExecutableNormalizedOperationFactory;
import java.util.List;

/** Límites por operación, calculados antes de ejecutar resolvers sobre los campos normalizados. */
public final class LimitesConsultaGraphQlInstrumentation extends SimplePerformantInstrumentation {
    static final int PROFUNDIDAD_MAXIMA = 8;
    static final long COSTO_MAXIMO = 1000;
    private static final int LIMITE_PAGINA_MAXIMO = 50;

    @Override
    public InstrumentationContext<ExecutionResult> beginExecuteOperation(
            InstrumentationExecuteOperationParameters parameters, InstrumentationState state) {
        var contexto = parameters.getExecutionContext();
        ExecutableNormalizedOperation operacion;
        try {
            operacion =
                    ExecutableNormalizedOperationFactory.createExecutableNormalizedOperation(
                            contexto.getGraphQLSchema(),
                            contexto.getDocument(),
                            contexto.getExecutionInput().getOperationName(),
                            contexto.getCoercedVariables(),
                            ExecutableNormalizedOperationFactory.Options.defaultOptions()
                                    .graphQLContext(contexto.getGraphQLContext())
                                    .locale(contexto.getLocale())
                                    .maxChildrenDepth(PROFUNDIDAD_MAXIMA));
        } catch (NonNullableValueCoercedAsNullException ex) {
            // Una variable nullable puede aportar null a un argumento no nullable con default.
            throw new AbortExecutionException(
                    List.of(
                            GraphqlErrorBuilder.newError()
                                    .errorType(graphql.ErrorType.ValidationError)
                                    .message(
                                            "Los argumentos de la consulta no pueden contener null en campos obligatorios")
                                    .build()));
        } catch (AbortExecutionException ex) {
            // No publicar documentos ni detalles internos de las salvaguardas del normalizador.
            throw new AbortExecutionException(
                    "La consulta supera los límites de análisis permitidos");
        }
        if (calcularCosto(operacion) > COSTO_MAXIMO) {
            throw new AbortExecutionException("La consulta supera la complejidad máxima de 1000");
        }
        return graphql.execution.instrumentation.SimpleInstrumentationContext.noOp();
    }

    static long calcularCosto(ExecutableNormalizedOperation operacion) {
        return costoCampos(operacion.getTopLevelFields());
    }

    private static long costoCampos(List<ExecutableNormalizedField> campos) {
        long total = 0;
        for (var campo : campos) {
            long hijos = costoCampos(campo.getChildren());
            if (campo.getParent() == null
                    && campo.getObjectTypeNames().contains("Query")
                    && campo.getFieldName().equals("donacionesParaGestion")) {
                Object valor = campo.getResolvedArguments().get("limite");
                int limite =
                        valor instanceof Integer n && n >= 1 && n <= LIMITE_PAGINA_MAXIMO
                                ? n
                                : LIMITE_PAGINA_MAXIMO;
                total += 100L + limite * Math.max(1, hijos);
            } else {
                total += 1 + hijos;
            }
            // Solo interesa el costo exacto hasta el presupuesto. La saturación evita
            // desbordamientos.
            if (total > COSTO_MAXIMO) return COSTO_MAXIMO + 1;
        }
        return total;
    }
}
