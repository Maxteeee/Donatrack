package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;

public class ReglaTipoNecesidad implements ReglaCompatibilidad {

    private final double puntajeExtraordinaria;
    private final double puntajeRecurrente;

    public ReglaTipoNecesidad() {
        this(1.0, 0.5);
    }

    public ReglaTipoNecesidad(double puntajeExtraordinaria, double puntajeRecurrente) {
        if (puntajeExtraordinaria < 0 || puntajeRecurrente < 0)
            throw new BusinessRuleException("Los puntajes no pueden ser negativos");
        this.puntajeExtraordinaria = puntajeExtraordinaria;
        this.puntajeRecurrente = puntajeRecurrente;
    }

    @Override
    public double calcular(DonacionSegmentada donacion, Necesidad necesidad) {
        return necesidad.getTipo() == TipoNecesidad.EXTRAORDINARIA
                ? puntajeExtraordinaria
                : puntajeRecurrente;
    }
}
