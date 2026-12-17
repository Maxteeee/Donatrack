package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.common.outbox.OutboxWriter;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ConfirmarDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.DatosDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.EventoDonacionIncentivosDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Los avisos de donación registrada y entregada se guardan en el outbox, dentro de la misma
 * transacción que la operación: si Incentivos no está disponible, la donación se registra o se
 * entrega igual y el aviso le llega cuando vuelve. El alta del perfil sigue siendo una llamada
 * directa (la importación CSV tiene sus propios reintentos).
 */
@Component
@Primary
public class IncentivosOutboxAdapter implements IncentivosPort {

    static final String ROUTING_KEY_REGISTRADA = "donacion.registrada";
    static final String ROUTING_KEY_CONFIRMADA = "donacion.confirmada";

    private final OutboxWriter outbox;
    private final IncentivosRestAdapter rest;

    @Value("${app.rabbitmq.incentivos.exchange}")
    private String exchange;

    public IncentivosOutboxAdapter(OutboxWriter outbox, IncentivosRestAdapter rest) {
        this.outbox = outbox;
        this.rest = rest;
    }

    @Override
    public void notificarNuevoDonante(Long donanteId, String nombre) {
        rest.notificarNuevoDonante(donanteId, nombre);
    }

    @Override
    public void enviarNuevaDonacion(Long donanteId, DatosDonacionDTO datos) {
        var evento = EventoDonacionIncentivosDTO.registrada(donanteId, datos);
        outbox.append(evento.eventId(), evento, exchange, ROUTING_KEY_REGISTRADA);
    }

    @Override
    public void enviarDonacionExitosa(Long donanteId, ConfirmarDonacionDTO datos) {
        var evento = EventoDonacionIncentivosDTO.confirmada(donanteId, datos);
        outbox.append(evento.eventId(), evento, exchange, ROUTING_KEY_CONFIRMADA);
    }
}
