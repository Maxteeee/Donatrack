package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesLecturaService;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notificaciones/leidas")
public class NotificacionesLecturaController {
    private final NotificacionesLecturaService lectura;

    public NotificacionesLecturaController(NotificacionesLecturaService lectura) {
        this.lectura = lectura;
    }

    @PatchMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void marcarTodasComoLeidas(
            @RequestParam TipoDestinatario destinatarioTipo,
            @RequestParam @Positive Long destinatarioId) {
        lectura.marcarTodasComoLeidas(destinatarioTipo, destinatarioId);
    }
}
