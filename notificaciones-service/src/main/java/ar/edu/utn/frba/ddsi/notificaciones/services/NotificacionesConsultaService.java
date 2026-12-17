package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificacionesConsultaService {
    private final NotificacionRepository notificaciones;

    public NotificacionesConsultaService(NotificacionRepository notificaciones) {
        this.notificaciones = notificaciones;
    }

    @Transactional(readOnly = true)
    public List<NotificacionResponse> obtenerPorDestinatario(
            TipoDestinatario tipo, Long destinatarioId) {
        return notificaciones
                .findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
                        tipo, destinatarioId)
                .stream()
                .map(
                        n ->
                                new NotificacionResponse(
                                        n.getId(),
                                        n.getTipo(),
                                        n.getTitulo(),
                                        n.getMensaje(),
                                        n.getFechaEmision(),
                                        n.getLeida()))
                .toList();
    }
}
