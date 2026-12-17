package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Notificaciones", description = "Endpoints para el envio de notificaciones")
@RequestMapping("/notificaciones")
public class NotificadorController {

    private final NotificadorService notificadorService;

    public NotificadorController(NotificadorService notificadorService) {
        this.notificadorService = notificadorService;
    }

    @PostMapping
    public ResponseEntity<String> procesarNotificacion(
            @Valid @RequestBody NotificacionRequest request) {
        try {

            notificadorService.procesarEnvio(request);

            return ResponseEntity.ok("Notificación procesada correctamente.");

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body("Error en los datos: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Error interno: " + e.getMessage());
        }
    }
}
