package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Notificacion;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.NotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoDestinatario;
import org.springframework.stereotype.Component;

@Component
public class NotificacionMapper {

    public NotificacionDTO toNotificacionDTO(Perfil perfil, ContenidoNotificacionDTO contenido) {
        return new NotificacionDTO(
                TipoDestinatario.DONANTE,
                perfil.getDonanteId(),
                contenido.tipo(),
                contenido.titulo(),
                contenido.mensaje(),
                contenido.fechaEmision());
    }
}
