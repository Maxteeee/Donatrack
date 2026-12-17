package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;

public class ListaParaEntregar implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        if (evento.getTipo() == TipoTransicionDonacion.PLANIFICAR_ENTREGA) {
            return;
        }

        if (evento.getTipo() == TipoTransicionDonacion.INICIAR_TRASLADO) {
            donacion.cambiarEstado(new EnTraslado(), evento.getMotivo());
            return;
        }

        throw new TransicionEstadoInvalidaException(this.nombre(), evento.getTipo().name());
    }

    @Override
    public String nombre() {
        return this.getClass().getSimpleName();
    }
}
