package ar.edu.utn.frba.ddsi.incentivos.clients;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Notificacion.NotificacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.NotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Component
@Primary
public class NotificacionesOutboxAdapter implements NotificacionesPort {

    private static final Logger log = LoggerFactory.getLogger(NotificacionesOutboxAdapter.class);

    private final OutboxWriter outbox;

    private final NotificacionMapper notificacionMapper;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    public NotificacionesOutboxAdapter(OutboxWriter outbox, NotificacionMapper notificacionMapper) {
        this.outbox = outbox;
        this.notificacionMapper = notificacionMapper;
        log.debug(">>> NotificacionesOutboxAdapter instanciado — usando Transactional Outbox");
    }

    @Override
    public void enviarNotificacion(Perfil perfil, ContenidoNotificacionDTO contenido) {
        NotificacionDTO datos = notificacionMapper.toNotificacionDTO(perfil, contenido);
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        datos.destinatarioTipo(),
                        datos.destinatarioId(),
                        datos.tipo(),
                        datos.titulo(),
                        datos.mensaje(),
                        datos.fechaEmision(),
                        UUID.randomUUID());

        log.debug(
                "Registrando evento de notificación a exchange '{}' con routing key '{}' para: {}",
                exchange,
                routingKey,
                perfil.getDonanteId());

        outbox.append(notificacion.eventId(), notificacion, exchange, routingKey);
    }
}
