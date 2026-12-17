package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;

public class Asignada implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        if (evento.getTipo() == TipoTransicionDonacion.ASIGNAR) {
            donacion.setEntidadAsignada(evento.getEntidadAsignada());
            donacion.cambiarEstado(new Asignada(), evento.getMotivo());
            return;
        }

        if (evento.getTipo() == TipoTransicionDonacion.PLANIFICAR_ENTREGA) {
            donacion.cambiarEstado(new ListaParaEntregar(), evento.getMotivo());
            return;
        }

        throw new TransicionEstadoInvalidaException(this.nombre(), evento.getTipo().name());
    }

    @Override
    public String nombre() {
        return this.getClass().getSimpleName();
    }
}
