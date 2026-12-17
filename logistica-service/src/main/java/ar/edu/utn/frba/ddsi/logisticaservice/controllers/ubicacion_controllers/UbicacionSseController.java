package ar.edu.utn.frba.ddsi.logisticaservice.controllers.ubicacion_controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.messaging.sse.UbicacionSseListener;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@Tag(
        name = "Ubicaciones - Tiempo Real",
        description = "Endpoints para suscribirse al stream de posiciones GPS mediante SSE")
@RequestMapping("/camiones")
@RequiredArgsConstructor
public class UbicacionSseController {

    private final UbicacionSseListener ubicacionSseListener;

    @GetMapping(path = "/ubicaciones/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter suscribir() {
        return ubicacionSseListener.suscribir();
    }

    @GetMapping(path = "/{id}/ubicaciones/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter suscribirPorCamion(@PathVariable String id) {
        return ubicacionSseListener.suscribir(id);
    }
}
