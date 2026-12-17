package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;

public class EnTraslado implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        switch (evento.getTipo()) {
            case ENTREGAR -> donacion.cambiarEstado(new Entregada(), evento.getMotivo());

            case FALLAR_ENTREGA -> donacion.cambiarEstado(new EntregaFallida(), evento.getMotivo());

            default ->
                    throw new TransicionEstadoInvalidaException(
                            this.nombre(), evento.getTipo().name());
        }
    }

    @Override
    public String nombre() {
        return this.getClass().getSimpleName();
    }
}
