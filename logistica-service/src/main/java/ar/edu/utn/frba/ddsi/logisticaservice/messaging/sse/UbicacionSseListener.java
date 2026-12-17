package ar.edu.utn.frba.ddsi.logisticaservice.messaging.sse;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.event.UbicacionRegistradaEvent;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.UbicacionDTO;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Slf4j
@Component
public class UbicacionSseListener {
    @Value("${app.sse.timeout:300000}")
    private long timeout;

    private record Emisor(SseEmitter emitter, String camionId) {}

    private final List<Emisor> emitters = new CopyOnWriteArrayList<>();

    public SseEmitter suscribir() {
        return registrar(null);
    }

    public SseEmitter suscribir(String camionId) {
        return registrar(camionId);
    }

    private SseEmitter registrar(String camionId) {
        SseEmitter emitter = new SseEmitter(timeout);
        emitters.add(new Emisor(emitter, camionId));

        emitter.onCompletion(() -> emitters.removeIf(e -> e.emitter().equals(emitter)));
        emitter.onTimeout(() -> emitters.removeIf(e -> e.emitter().equals(emitter)));
        emitter.onError(e -> emitters.removeIf(em -> em.emitter().equals(emitter)));

        return emitter;
    }

    @EventListener
    public void onUbicacionRegistrada(UbicacionRegistradaEvent evento) {
        UbicacionDTO ubicacion = evento.ubicacion();
        log.debug("Enviando SSE para el camión: {}", ubicacion.camionId());

        for (Emisor emisor : emitters) {
            if (emisor.camionId() == null || emisor.camionId().equals(ubicacion.camionId())) {
                try {
                    emisor.emitter()
                            .send(
                                    SseEmitter.event()
                                            .name("ubicacion")
                                            .data(ubicacion, MediaType.APPLICATION_JSON));
                } catch (IOException e) {
                    emitters.remove(emisor);
                }
            }
        }
    }
}
