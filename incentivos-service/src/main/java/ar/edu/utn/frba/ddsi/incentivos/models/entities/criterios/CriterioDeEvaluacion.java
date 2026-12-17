package ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ContextoProgreso;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "criterio_de_evaluacion")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_criterio")
@NoArgsConstructor
public abstract class CriterioDeEvaluacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public abstract boolean aplicaA(EventoIncentivo evento);

    public abstract boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento);

    public abstract boolean progresa(ContextoProgreso contexto, EventoIncentivo evento);

    public abstract int calcularNuevoProgreso(ContextoProgreso contexto, EventoIncentivo evento);
}
