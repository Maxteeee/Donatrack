package ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;

public interface EstadoDonacion {
    void manejar(EventoDonacion evento, DonacionSegmentada donacion);

    String nombre();
}
