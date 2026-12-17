package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;

public class Deposito implements EstadoDonacion {

    @Override
    public void manejar(EventoDonacion evento, DonacionSegmentada donacion) {

        switch (evento.getTipo()) {
            case ASIGNAR -> {
                donacion.setEntidadAsignada(evento.getEntidadAsignada());

                donacion.cambiarEstado(new Asignada(), evento.getMotivo());
            }

            case VENCER -> donacion.cambiarEstado(new Vencida(), evento.getMotivo());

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
