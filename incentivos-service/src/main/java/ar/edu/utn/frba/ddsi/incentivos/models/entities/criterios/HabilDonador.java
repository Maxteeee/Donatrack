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
@DiscriminatorValue("HABIL_DONADOR")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class HabilDonador extends CriterioDeEvaluacion {

    @Column(name = "cantidad_bienes_requerida")
    private Integer cantidadBienesRequerida;

    public HabilDonador(Integer cantidadBienesRequerida) {
        this.cantidadBienesRequerida = cantidadBienesRequerida;
    }

    @Override
    public boolean aplicaA(EventoIncentivo evento) {
        return evento.getTipoEvento() == TipoEvento.DONACION_REGISTRADA
                && evento.getCantidadBienes() > 0;
    }

    @Override
    public boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento) {
        return false;
    }

    @Override
    public boolean progresa(ContextoProgreso contexto, EventoIncentivo evento) {
        return evento.getCantidadBienes() >= cantidadBienesRequerida;
    }

    @Override
    public int calcularNuevoProgreso(ContextoProgreso contexto, EventoIncentivo evento) {
        return evento.getCantidadBienes();
    }
}
