package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.NotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDestinatario;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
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
    private final NotificacionesRestAdapter contactos;

    @Value("${app.rabbitmq.exchange}")
    private String exchange;

    @Value("${app.rabbitmq.routing-key}")
    private String routingKey;

    public NotificacionesOutboxAdapter(OutboxWriter outbox, NotificacionesRestAdapter contactos) {
        this.contactos = contactos;
        this.outbox = outbox;
        log.debug(">>> NotificacionesOutboxAdapter instanciado — usando Transactional Outbox");
    }

    @Override
    public void enviarNotificacion(Donante donante, ContenidoNotificacionDTO contenido) {
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        TipoDestinatario.DONANTE,
                        donante.getId(),
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision(),
                        UUID.randomUUID());
        enviar(notificacion);
    }

    @Override
    public void enviarNotificacion(
            EntidadBeneficiaria entidadBeneficiaria, ContenidoNotificacionDTO contenido) {
        NotificacionDTO notificacion =
                new NotificacionDTO(
                        TipoDestinatario.ENTIDAD_BENEFICIARIA,
                        entidadBeneficiaria.getId(),
                        contenido.tipo(),
                        contenido.titulo(),
                        contenido.mensaje(),
                        contenido.fechaEmision(),
                        UUID.randomUUID());
        enviar(notificacion);
    }

    @Override
    public void sincronizarContactoDonante(Donante donante) {
        contactos.sincronizarContactoDonante(donante);
    }

    @Override
    public void sincronizarContactoEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) {
        contactos.sincronizarContactoEntidadBeneficiaria(entidadBeneficiaria);
    }

    private void enviar(NotificacionDTO notificacion) {
        log.debug(
                "Registrando evento de notificación a exchange '{}' con routing key '{}' para destinatario ID: {}",
                exchange,
                routingKey,
                notificacion.destinatarioId());

        outbox.append(notificacion.eventId(), notificacion, exchange, routingKey);
    }
}
