package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;

public class ReglaCoberturaVolumen implements ReglaCompatibilidad {

    @Override
    public double calcular(DonacionSegmentada donacion, Necesidad necesidad) {
        double cantRequerida = necesidad.getCantidadSolicitada();
        if (cantRequerida == 0) return 0.0;

        double r = donacion.getCantidadTotal() / cantRequerida;
        return r <= 1 ? r : 1.0 / r;
    }
}
