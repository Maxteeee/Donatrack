package ar.edu.utn.frba.ddsi.incentivos.services.ports;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;

public interface NotificacionesPort {
    void enviarNotificacion(Perfil perfil, ContenidoNotificacionDTO contenido);
}
