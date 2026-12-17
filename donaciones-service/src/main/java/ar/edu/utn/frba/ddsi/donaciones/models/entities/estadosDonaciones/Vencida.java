package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.CambioEstado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;

public class Vencida implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        // se puede desmarcar el vencimiento
        if (evento.getTipo() == TipoTransicionDonacion.RESTAURAR) {
            CambioEstado vencimiento = donacion.getHistorial().getLast();
            switch (vencimiento.getEstadoAnterior()) {
                case "Deposito" -> donacion.cambiarEstado(new Deposito(), evento.getMotivo());
                case "Asignada" -> donacion.cambiarEstado(new Asignada(), evento.getMotivo());
                default ->
                        throw new TransicionEstadoInvalidaException(
                                this.nombre(), evento.getTipo().name());
            }
            return;
        }

        throw new TransicionEstadoInvalidaException(this.nombre(), evento.getTipo().name());
    }

    @Override
    public String nombre() {
        return this.getClass().getSimpleName();
    }
}
