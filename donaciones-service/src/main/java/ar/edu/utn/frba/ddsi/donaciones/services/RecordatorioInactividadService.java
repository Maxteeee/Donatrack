package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecordatorioInactividadService {
    private final NotificacionesPort notificaciones;

    public RecordatorioInactividadService(NotificacionesPort notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional
    public void solicitar(Donante donante, ContenidoNotificacionDTO contenido) {
        notificaciones.enviarNotificacion(donante, contenido);
    }
}
