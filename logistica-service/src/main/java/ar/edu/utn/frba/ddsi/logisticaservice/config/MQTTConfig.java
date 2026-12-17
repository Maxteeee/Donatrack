package ar.edu.utn.frba.ddsi.logisticaservice.config;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionPosicionDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.UbicacionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hivemq.client.mqtt.MqttClient;
import com.hivemq.client.mqtt.datatypes.MqttQos;
import com.hivemq.client.mqtt.mqtt3.Mqtt3AsyncClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class MQTTConfig {

    private final UbicacionService ubicacionService;
    private final ObjectMapper objectMapper;

    @Value("${app.mqtt.broker}")
    private String broker;

    @Value("${app.mqtt.client-id}")
    private String clientId;

    private Mqtt3AsyncClient client;

    @PostConstruct
    public void connectAndSubscribe() {
        var uri = broker.replace("tcp://", "").split(":");
        var host = uri[0];
        var port = Integer.parseInt(uri[1]);

        client =
                MqttClient.builder()
                        .useMqttVersion3()
                        .identifier(clientId)
                        .serverHost(host)
                        .serverPort(port)
                        .buildAsync();

        client.connect()
                .whenComplete(
                        (connAck, throwable) -> {
                            if (throwable != null) {
                                log.error(
                                        "Error conectando a HiveMQ en {}:{}",
                                        host,
                                        port,
                                        throwable);
                                return;
                            }
                            log.debug("Conectado a HiveMQ broker en {}:{}", host, port);

                            client.subscribeWith()
                                    .topicFilter("camion/+/posicion")
                                    .qos(MqttQos.AT_LEAST_ONCE)
                                    .callback(
                                            publish -> {
                                                try {
                                                    String topic = publish.getTopic().toString();
                                                    String camionId = topic.split("/")[1];
                                                    CamionPosicionDTO posicion =
                                                            objectMapper.readValue(
                                                                    publish.getPayloadAsBytes(),
                                                                    CamionPosicionDTO.class);
                                                    ubicacionService.registrarPosicion(
                                                            camionId, posicion);
                                                } catch (Exception e) {
                                                    log.error("Error procesando mensaje MQTT", e);
                                                }
                                            })
                                    .send()
                                    .whenComplete(
                                            (subAck, subThrowable) -> {
                                                if (subThrowable != null) {
                                                    log.error(
                                                            "Error al suscribirse a camion/+/posicion",
                                                            subThrowable);
                                                } else {
                                                    log.debug("Suscrito a camion/+/posicion");
                                                }
                                            });
                        });
    }

    @PreDestroy
    public void disconnect() {
        if (client != null) {
            client.disconnect();
        }
    }
}
