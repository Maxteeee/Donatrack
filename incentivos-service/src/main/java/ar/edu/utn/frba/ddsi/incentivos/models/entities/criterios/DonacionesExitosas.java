package ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ContextoProgreso;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@DiscriminatorValue("DONACIONES_EXITOSAS")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DonacionesExitosas extends CriterioDeEvaluacion {

    @Column(name = "objetivo")
    private Integer objetivo;

    public DonacionesExitosas(Integer objetivo) {
        this.objetivo = objetivo;
    }

    @Override
    public boolean aplicaA(EventoIncentivo evento) {
        return evento.getTipoEvento() == TipoEvento.DONACION_EXITOSA;
    }

    @Override
    public boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento) {
        return false;
    }

    @Override
    public boolean progresa(ContextoProgreso contexto, EventoIncentivo evento) {
        return contexto.getCantidadActual() < objetivo;
    }

    @Override
    public int calcularNuevoProgreso(ContextoProgreso contexto, EventoIncentivo evento) {
        return contexto.getCantidadActual() + 1;
    }
}
