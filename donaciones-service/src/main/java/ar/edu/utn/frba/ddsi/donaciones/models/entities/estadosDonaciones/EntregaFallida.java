package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;

public class EntregaFallida implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        if (evento.getTipo() == TipoTransicionDonacion.VOLVER_A_DEPOSITO) {
            donacion.cambiarEstado(new Deposito(), evento.getMotivo());
            return;
        }

        if (evento.getTipo() == TipoTransicionDonacion.REASIGNAR_POR_FALLO) {
            if (evento.getEntidadAsignada() != null) {
                donacion.setEntidadAsignada(evento.getEntidadAsignada());
            }
            donacion.cambiarEstado(new Asignada(), evento.getMotivo());
            return;
        }

        throw new TransicionEstadoInvalidaException(this.nombre(), evento.getTipo().name());
    }

    @Override
    public String nombre() {
        return this.getClass().getSimpleName();
    }
}
