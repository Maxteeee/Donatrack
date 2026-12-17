package ar.edu.utn.frba.ddsi.logisticaservice.simulator;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionPosicionDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hivemq.client.mqtt.MqttClient;
import com.hivemq.client.mqtt.datatypes.MqttQos;
import com.hivemq.client.mqtt.mqtt3.Mqtt3BlockingClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CamionSimulador {

    private static final int PASOS_POR_TRAMO = 12;

    private final ObjectMapper objectMapper;
    private final String host;
    private final int port;
    private Mqtt3BlockingClient client;

    private final ConcurrentHashMap<String, ScheduledFuture<?>> activos = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler;

    @Autowired
    public CamionSimulador(ObjectMapper objectMapper, @Value("${app.mqtt.broker}") String broker) {
        this(objectMapper, broker, Executors.newScheduledThreadPool(4));
    }

    CamionSimulador(ObjectMapper objectMapper, String broker, ScheduledExecutorService scheduler) {
        this.objectMapper = objectMapper;
        this.scheduler = scheduler;
        var uri = broker.replace("tcp://", "").split(":");
        this.host = uri[0];
        this.port = Integer.parseInt(uri[1]);
    }

    @PostConstruct
    public void connect() {
        client =
                MqttClient.builder()
                        .useMqttVersion3()
                        .identifier("camion-simulador")
                        .serverHost(host)
                        .serverPort(port)
                        .buildBlocking();
        client.connect();
        log.debug("Cliente MQTT del simulador conectado a {}:{}", host, port);
    }

    public synchronized void iniciar(String camionId) {
        if (activos.containsKey(camionId)) {
            log.warn("Simulación ya activa para {}", camionId);
            return;
        }

        var random = new Random();
        double latBase = -34.6037 + (random.nextDouble() - 0.5) * 0.1;
        double lonBase = -58.3816 + (random.nextDouble() - 0.5) * 0.1;

        ScheduledFuture<?> tarea =
                scheduler.scheduleAtFixedRate(
                        () ->
                                publicar(
                                        camionId,
                                        latBase + (random.nextDouble() - 0.5) * 0.002,
                                        lonBase + (random.nextDouble() - 0.5) * 0.002),
                        0,
                        5,
                        TimeUnit.SECONDS);
        activos.put(camionId, tarea);

        log.info("Simulación iniciada para camión {}", camionId);
    }

    public synchronized void iniciar(String camionId, List<double[]> recorrido) {
        if (activos.containsKey(camionId)) {
            log.warn("Simulación ya activa para {}", camionId);
            return;
        }

        List<double[]> puntos = puntosDelRecorrido(recorrido);
        AtomicInteger siguiente = new AtomicInteger();

        ScheduledFuture<?> tarea =
                scheduler.scheduleAtFixedRate(
                        () -> {
                            double[] punto = puntos.get(siguiente.getAndIncrement());
                            publicar(camionId, punto[0], punto[1]);
                            if (siguiente.get() == puntos.size()) {
                                detener(camionId);
                            }
                        },
                        0,
                        5,
                        TimeUnit.SECONDS);
        activos.put(camionId, tarea);

        log.info("Simulación iniciada para camión {}", camionId);
    }

    private static List<double[]> puntosDelRecorrido(List<double[]> recorrido) {
        List<double[]> puntos = new ArrayList<>();
        for (int i = 1; i < recorrido.size(); i++) {
            double[] desde = recorrido.get(i - 1);
            double[] hasta = recorrido.get(i);
            for (int paso = 1; paso <= PASOS_POR_TRAMO; paso++) {
                double avance = (double) paso / PASOS_POR_TRAMO;
                puntos.add(
                        new double[] {
                            desde[0] + (hasta[0] - desde[0]) * avance,
                            desde[1] + (hasta[1] - desde[1]) * avance
                        });
            }
        }
        return puntos;
    }

    private void publicar(String camionId, double lat, double lon) {
        try {
            client.publishWith()
                    .topic("camion/" + camionId + "/posicion")
                    .payload(
                            objectMapper.writeValueAsBytes(
                                    new CamionPosicionDTO(lat, lon, Instant.now())))
                    .qos(MqttQos.AT_LEAST_ONCE)
                    .send();

            log.debug(
                    "Posición publicada para {}: {},{}",
                    camionId,
                    String.format("%.4f", lat),
                    String.format("%.4f", lon));

        } catch (Exception e) {
            log.error("Error publicando posición para {}", camionId, e);
        }
    }

    public synchronized void detener(String camionId) {
        ScheduledFuture<?> tarea = activos.remove(camionId);
        if (tarea != null) tarea.cancel(false);
        log.info("Simulación detenida para camión {}", camionId);
    }

    @PreDestroy
    public synchronized void detenerTodas() {
        activos.values().forEach(tarea -> tarea.cancel(false));
        activos.clear();
        scheduler.shutdown();
        if (client != null) {
            client.disconnect();
        }
    }
}
