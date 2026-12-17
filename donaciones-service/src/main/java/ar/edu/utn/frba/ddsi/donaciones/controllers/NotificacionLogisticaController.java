package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Notificaciones.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.NotificacionLogisticaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/notificaciones-logistica")
@Tag(name = "Notificacion Logistica", description = "Avisos de una entrega a sus participantes")
public class NotificacionLogisticaController {
    private final NotificacionLogisticaService service;

    public NotificacionLogisticaController(NotificacionLogisticaService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<Void> recibirNotificacion(
            @Valid @RequestBody NotificacionEntregaRequestDTO request) {
        service.notificarEntrega(request);
        return ResponseEntity.ok().build();
    }
}
