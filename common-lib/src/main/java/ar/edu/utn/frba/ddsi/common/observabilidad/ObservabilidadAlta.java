package ar.edu.utn.frba.ddsi.common.observabilidad;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.api.metrics.DoubleHistogram;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.StatusCode;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/** Usa el SDK instalado por el agente; no agrega otro exporter ni captura datos del formulario. */
public final class ObservabilidadAlta {
    private static final Logger log = LoggerFactory.getLogger(ObservabilidadAlta.class);
    private static final AttributeKey<String> TIPO = AttributeKey.stringKey("tipo");
    private static final AttributeKey<String> RESULTADO = AttributeKey.stringKey("resultado");
    private static final Set<String> RECHAZOS =
            Set.of("BusinessRuleException", "ValidationException", "PerfilAlreadyExistsException");
    private final Tracer tracer;
    private final LongCounter altas;
    private final DoubleHistogram duracion;
    private final DoubleHistogram etapas;

    public ObservabilidadAlta(OpenTelemetry telemetry) {
        tracer = telemetry.getTracer("donatrack.usuarios");
        var meter = telemetry.getMeter("donatrack.usuarios");
        altas =
                meter.counterBuilder("usuarios.alta")
                        .setDescription("Altas manuales procesadas por el frontend")
                        .build();
        var limites = List.of(0.01, 0.05, 0.1, 0.25, 0.5, 1.0, 2.5, 5.0, 10.0, 30.0, 60.0);
        duracion =
                meter.histogramBuilder("usuarios.alta.duracion")
                        .setUnit("s")
                        .setDescription("Duración completa del registro manual")
                        .setExplicitBucketBoundariesAdvice(limites)
                        .build();
        etapas =
                meter.histogramBuilder("usuarios.alta.etapa.duracion")
                        .setUnit("s")
                        .setDescription("Duración y resultado de cada etapa del alta")
                        .setExplicitBucketBoundariesAdvice(limites)
                        .build();
    }

    private static class Global {
        private static final ObservabilidadAlta INSTANCIA =
                new ObservabilidadAlta(GlobalOpenTelemetry.get());
    }

    public static ObservabilidadAlta actual() {
        return Global.INSTANCIA;
    }

    /** IDs internos solo en la traza; nunca en las etiquetas de métricas. */
    public static void identificarUsuario(Long usuarioId) {
        if (usuarioId != null) Span.current().setAttribute("usuario.id", usuarioId);
    }

    public Operacion iniciarRegistro(String tipo, String origen) {
        return new Operacion("registro", tipo, origen, true);
    }

    public Operacion iniciarEtapa(String etapa, String tipo) {
        return new Operacion(etapa, tipo, "servicio", false);
    }

    public <T> T etapa(String etapa, String tipo, Supplier<T> accion) {
        try (var operacion = iniciarEtapa(etapa, tipo)) {
            try {
                return accion.get();
            } catch (RuntimeException error) {
                operacion.fallar(error);
                throw error;
            }
        }
    }

    public void ejecutar(String etapa, String tipo, Runnable accion) {
        etapa(
                etapa,
                tipo,
                () -> {
                    accion.run();
                    return null;
                });
    }

    /** Clasificación acotada: jamás usar mensajes de error, emails o IDs como etiquetas. */
    public static String resultado(Throwable error) {
        Throwable causa = error;
        for (int nivel = 0; causa != null && nivel < 16; nivel++, causa = causa.getCause()) {
            if (causa instanceof RestClientResponseException respuesta
                    && esRechazo(respuesta.getStatusCode().value())) return "rechazado";
            if (causa instanceof ResponseStatusException respuesta
                    && esRechazo(respuesta.getStatusCode().value())) return "rechazado";
            if (RECHAZOS.contains(causa.getClass().getSimpleName())
                    || causa instanceof IllegalArgumentException) return "rechazado";
        }
        return "error";
    }

    private static boolean esRechazo(int status) {
        return status >= 400 && status < 500 && status != 408 && status != 429;
    }

    public final class Operacion implements AutoCloseable {
        private final String etapa;
        private final String tipo;
        private final String origen;
        private final boolean registro;
        private final long inicio = System.nanoTime();
        private final Span span;
        private final Scope scope;
        private final Context contexto;
        private String resultado;
        private boolean cerrada;

        private Operacion(String etapa, String tipo, String origen, boolean registro) {
            this.etapa = etapa;
            this.tipo = tipo;
            this.origen = origen;
            this.registro = registro;
            this.resultado = registro ? "rechazado" : "exito";
            span =
                    tracer.spanBuilder("usuarios.alta." + etapa)
                            .setAttribute("alta.tipo", tipo)
                            .setAttribute("alta.origen", origen)
                            .startSpan();
            contexto = Context.current().with(span);
            scope = contexto.makeCurrent();
        }

        public void exito() {
            resultado = "exito";
        }

        public void rechazar() {
            resultado = "rechazado";
        }

        public void fallar(Throwable error) {
            resultado = ObservabilidadAlta.resultado(error);
            span.addEvent(
                    "fallo",
                    Attributes.of(
                            AttributeKey.stringKey("error.type"), error.getClass().getName()));
            if ("error".equals(resultado)) span.setStatus(StatusCode.ERROR);
        }

        public void error() {
            resultado = "error";
            span.setStatus(StatusCode.ERROR);
        }

        @Override
        public void close() {
            if (cerrada) return;
            cerrada = true;
            if (TransactionSynchronizationManager.isActualTransactionActive()
                    && TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCompletion(int status) {
                                if (status != STATUS_COMMITTED && "exito".equals(resultado))
                                    error();
                                terminar();
                            }
                        });
                scope.close();
            } else {
                try {
                    terminar();
                } finally {
                    scope.close();
                }
            }
        }

        private void terminar() {
            try {
                span.setAttribute("alta.resultado", resultado);
                double segundos = (System.nanoTime() - inicio) / 1_000_000_000.0;
                var atributos = Attributes.builder().put(TIPO, tipo).put(RESULTADO, resultado);
                if (registro) {
                    atributos.put("origen", origen);
                    altas.add(1, atributos.build(), contexto);
                    duracion.record(segundos, atributos.build(), contexto);
                    if ("exito".equals(resultado))
                        log.info("Alta de usuario completada: tipo={}, origen={}", tipo, origen);
                    else if ("error".equals(resultado))
                        log.warn("Alta de usuario fallida: tipo={}, origen={}", tipo, origen);
                    else log.debug("Alta de usuario rechazada: tipo={}, origen={}", tipo, origen);
                } else {
                    atributos.put("etapa", etapa);
                    etapas.record(segundos, atributos.build(), contexto);
                }
            } finally {
                span.end();
            }
        }
    }
}
