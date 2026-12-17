package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesConsultaService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notificaciones")
public class NotificacionesConsultaController {
    private final NotificacionesConsultaService consultas;

    public NotificacionesConsultaController(NotificacionesConsultaService consultas) {
        this.consultas = consultas;
    }

    @GetMapping
    public List<NotificacionResponse> obtener(
            @RequestParam TipoDestinatario destinatarioTipo,
            @RequestParam @Positive Long destinatarioId) {
        return consultas.obtenerPorDestinatario(destinatarioTipo, destinatarioId);
    }
}
