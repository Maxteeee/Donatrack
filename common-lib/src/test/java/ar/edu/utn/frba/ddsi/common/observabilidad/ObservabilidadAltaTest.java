package ar.edu.utn.frba.ddsi.common.observabilidad;

import static org.junit.jupiter.api.Assertions.*;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.testing.exporter.InMemoryMetricReader;
import io.opentelemetry.sdk.testing.exporter.InMemorySpanExporter;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.HttpClientErrorException;

class ObservabilidadAltaTest {
    private final InMemorySpanExporter spans = InMemorySpanExporter.create();
    private final InMemoryMetricReader metricas = InMemoryMetricReader.create();
    private final OpenTelemetrySdk sdk =
            OpenTelemetrySdk.builder()
                    .setTracerProvider(
                            SdkTracerProvider.builder()
                                    .addSpanProcessor(SimpleSpanProcessor.create(spans))
                                    .build())
                    .setMeterProvider(
                            SdkMeterProvider.builder().registerMetricReader(metricas).build())
                    .build();
    private final ObservabilidadAlta observabilidad = new ObservabilidadAlta(sdk);

    @AfterEach
    void cerrar() {
        sdk.close();
    }

    @Test
    void vinculaEtapasAlRegistroYCuentaUnSoloResultado() {
        try (var registro = observabilidad.iniciarRegistro("donante_humano", "publico")) {
            assertEquals(42, observabilidad.etapa("crear_cuenta", "donante_humano", () -> 42));
            registro.exito();
        }
        var etapa = spans.getFinishedSpanItems().get(0);
        var registro = spans.getFinishedSpanItems().get(1);
        assertEquals("usuarios.alta.registro", registro.getName());
        assertEquals(registro.getTraceId(), etapa.getTraceId());
        assertEquals(registro.getSpanId(), etapa.getParentSpanId());
        var contador =
                metricas.collectAllMetrics().stream()
                        .filter(m -> m.getName().equals("usuarios.alta"))
                        .findFirst()
                        .orElseThrow();
        var punto = contador.getLongSumData().getPoints().iterator().next();
        assertEquals(1, punto.getValue());
        assertEquals("exito", punto.getAttributes().get(AttributeKey.stringKey("resultado")));
        assertEquals(3, punto.getAttributes().size());
    }

    @Test
    void distingueRechazosDeErroresSinCapturarElMensajeSensible() {
        try (var registro = observabilidad.iniciarRegistro("donante_humano", "publico")) {
            registro.fallar(new HttpClientErrorException(HttpStatus.CONFLICT));
        }
        try (var registro = observabilidad.iniciarRegistro("donante_humano", "publico")) {
            registro.fallar(
                    new IllegalStateException("email=persona@example.org password=secreto"));
        }
        var rechazado = spans.getFinishedSpanItems().get(0);
        var fallido = spans.getFinishedSpanItems().get(1);
        assertEquals(
                "rechazado",
                rechazado.getAttributes().get(AttributeKey.stringKey("alta.resultado")));
        assertEquals(StatusCode.UNSET, rechazado.getStatus().getStatusCode());
        assertEquals(
                "error", fallido.getAttributes().get(AttributeKey.stringKey("alta.resultado")));
        assertEquals(StatusCode.ERROR, fallido.getStatus().getStatusCode());
        assertFalse(fallido.toString().contains("persona@example.org"));
        assertFalse(fallido.toString().contains("secreto"));
        var contador =
                metricas.collectAllMetrics().stream()
                        .filter(m -> m.getName().equals("usuarios.alta"))
                        .findFirst()
                        .orElseThrow();
        assertEquals(2, contador.getLongSumData().getPoints().size());
    }

    @Test
    void noDeclaraExitosaUnaEtapaSiLaTransaccionRevierte() {
        var tx = new TransactionTemplate(new TransaccionesSinRecursos());
        tx.executeWithoutResult(
                status -> {
                    observabilidad.etapa("persistir_perfil", "donante_humano", () -> 42);
                    assertTrue(spans.getFinishedSpanItems().isEmpty());
                    status.setRollbackOnly();
                });
        var etapa = spans.getFinishedSpanItems().getFirst();
        assertEquals("error", etapa.getAttributes().get(AttributeKey.stringKey("alta.resultado")));
        assertEquals(StatusCode.ERROR, etapa.getStatus().getStatusCode());
        var duracion =
                metricas.collectAllMetrics().stream()
                        .filter(m -> m.getName().equals("usuarios.alta.etapa.duracion"))
                        .findFirst()
                        .orElseThrow();
        assertEquals(
                "error",
                duracion.getHistogramData()
                        .getPoints()
                        .iterator()
                        .next()
                        .getAttributes()
                        .get(AttributeKey.stringKey("resultado")));
    }

    private static class TransaccionesSinRecursos extends AbstractPlatformTransactionManager {
        @Override
        protected Object doGetTransaction() {
            return new Object();
        }

        @Override
        protected void doBegin(Object transaction, TransactionDefinition definition) {
            // Spring administra las sincronizaciones sin una base de datos.
        }

        @Override
        protected void doCommit(DefaultTransactionStatus status) {
            // Sin recursos externos que confirmar.
        }

        @Override
        protected void doRollback(DefaultTransactionStatus status) {
            // Sin recursos externos que revertir.
        }
    }
}
