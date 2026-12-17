package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;

public interface ReglaCompatibilidad {
    double calcular(DonacionSegmentada donacion, Necesidad necesidad);
}
