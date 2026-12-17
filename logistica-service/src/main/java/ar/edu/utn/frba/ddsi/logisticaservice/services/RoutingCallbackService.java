package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.logisticaservice.config.RoutingProperties;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.PlanningResultDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RoutingErrorDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.RoutingEventWrapper;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Parada;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CallBackRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper.RutaMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class RoutingCallbackService {

    private final ObjectMapper objectMapper;
    private final RoutingProperties routingProperties;
    private final EntregaService entregaService;
    private final RutaRepository rutaRepository;
    private final CamionService camionService;
    private final CamionRepository camionRepository;
    private final CallBackRepository callBackRepository;

    public void procesarCallback(String cuerpo, String firma) {

        // validar firma, tarda milisegundos
        if (!validarFirma(cuerpo, firma)) {
            throw new SecurityException("Invalid signature");
        }

        // Obtenemos el ID y vemos si ya lo procesamos
        String eventId = obtenerEventId(cuerpo);

        if (!callBackRepository.registrarSiNoExiste(eventId)) {
            log.debug("Callback {} ya fue recibido. Se ignora.", eventId);
            return;
        }

        // Hilo para correr la ejecucion en paralelo
        CompletableFuture.runAsync(
                () -> {
                    try {
                        JsonNode root = objectMapper.readTree(cuerpo);
                        String eventType = root.get("event_type").asText();

                        if ("routing.completed".equals(eventType)) {
                            RoutingEventWrapper<PlanningResultDTO> eventoExito =
                                    objectMapper.readValue(cuerpo, new TypeReference<>() {});
                            procesarExito(eventoExito);

                        } else if ("routing.failed".equals(eventType)) {
                            RoutingEventWrapper<RoutingErrorDTO> eventoError =
                                    objectMapper.readValue(cuerpo, new TypeReference<>() {});
                            procesarError(eventoError);

                        } else {
                            log.warn("Tipo de evento desconocido: {}", eventType);
                        }

                    } catch (Exception e) {
                        log.error("No se pudo procesar el callback: eventId={}", eventId, e);
                    }
                });
    }

    private boolean validarFirma(String cuerpo, String firmaRecibida) {

        if (firmaRecibida == null || firmaRecibida.isBlank()) {
            log.warn("La firma recibida en el webhook es nula o está vacía");
            return false;
        }

        try {
            String firmaCalculada = "sha256=" + generarHmacSha256(cuerpo);

            byte[] expected = firmaCalculada.getBytes(StandardCharsets.UTF_8);
            byte[] received = firmaRecibida.getBytes(StandardCharsets.UTF_8);

            return MessageDigest.isEqual(expected, received);

        } catch (Exception e) {
            return false;
        }
    }

    private String generarHmacSha256(String data) {

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec keySpec =
                    new SecretKeySpec(
                            routingProperties.clientSecret().getBytes(StandardCharsets.UTF_8),
                            "HmacSHA256");

            mac.init(keySpec);

            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (Exception e) {
            throw new RuntimeException("Error generando firma HMAC", e);
        }
    }

    private String obtenerEventId(String cuerpo) {

        try {
            JsonNode json = objectMapper.readTree(cuerpo);
            return json.get("event_id").asText();

        } catch (Exception e) {
            throw new IllegalArgumentException("No se pudo obtener event_id del callback", e);
        }
    }

    private void procesarExito(RoutingEventWrapper<PlanningResultDTO> evento) {

        PlanningResultDTO data = evento.data();

        for (RouteResultDTO route : data.routes()) {

            Camion camion =
                    camionRepository
                            .findById(route.truckId())
                            .orElseThrow(
                                    () ->
                                            new IllegalArgumentException(
                                                    "Camion no encontrado: " + route.truckId()));

            Ruta ruta = RutaMapper.construirRutaBase(route);
            ruta.setCamionId(route.truckId());

            List<Parada> paradas = entregaService.construirParadas(route.stops());

            ruta.setParadas(paradas);

            if (camion.getRutaActualId() != null
                    && !camion.getRutaActualId().equals(ruta.getId())) {
                throw new IllegalStateException(
                        "El camión ya tiene otra ruta activa: " + camion.getId());
            }

            entregaService.marcarEntregasComoPlanificadas(route);

            rutaRepository.guardar(ruta);

            if (camion.getRutaActualId() == null) {
                camionService.asignarRuta(camion, ruta);
            }
            LogNegocio.info(
                    log,
                    "Ruta planificada: rutaId={}, camionId={}, paradas={}",
                    ruta.getId(),
                    route.truckId(),
                    paradas.size());
        }

        entregaService.procesarEntregasNoAsignadas(data.unassignedDeliveries());
    }

    private void procesarError(RoutingEventWrapper<RoutingErrorDTO> eventoError) {

        RoutingErrorDTO errorData = eventoError.data();

        log.error(
                "Planificación rechazada por el motor de ruteo: requestId={}, codigo={}",
                eventoError.requestId(),
                errorData.code());
    }
}
