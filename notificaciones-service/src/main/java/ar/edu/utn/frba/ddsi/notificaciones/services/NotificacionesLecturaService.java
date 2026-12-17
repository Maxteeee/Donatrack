package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionesLecturaService {
    private final NotificacionRepository notificaciones;

    public NotificacionesLecturaService(NotificacionRepository notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional
    public void marcarTodasComoLeidas(TipoDestinatario tipo, Long destinatarioId) {
        notificaciones.marcarTodasComoLeidas(tipo, destinatarioId);
    }
}
