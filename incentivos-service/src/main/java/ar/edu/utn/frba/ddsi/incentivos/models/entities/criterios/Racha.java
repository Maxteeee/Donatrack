package ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ContextoProgreso;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import java.time.YearMonth;

@Entity
@DiscriminatorValue("RACHA")
public class Racha extends CriterioDeEvaluacion {

    public Racha() {}

    @Override
    public boolean aplicaA(EventoIncentivo evento) {
        return evento.getTipoEvento() == TipoEvento.DONACION_REGISTRADA;
    }

    @Override
    public boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento) {
        return contexto.getFechaUltimaActualizacion() != null
                && contexto.getFechaUltimaActualizacion()
                        .isBefore(evento.getFecha().minusMonths(1));
    }

    @Override
    public boolean progresa(ContextoProgreso contexto, EventoIncentivo evento) {
        if (contexto.getFechaUltimaActualizacion() == null) return true;
        YearMonth mesEvento = YearMonth.from(evento.getFecha());
        YearMonth mesUltimo = YearMonth.from(contexto.getFechaUltimaActualizacion());
        return !mesEvento.equals(mesUltimo); // solo progresa si es un mes nuevo
    }

    @Override
    public int calcularNuevoProgreso(ContextoProgreso contexto, EventoIncentivo evento) {
        return contexto.getCantidadActual() + 1;
    }
}
