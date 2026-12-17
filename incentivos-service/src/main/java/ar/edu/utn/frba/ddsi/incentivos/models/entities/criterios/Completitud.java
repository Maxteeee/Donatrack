package ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.ContextoProgreso;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.EventoIncentivo;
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
@DiscriminatorValue("COMPLETITUD")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Completitud extends CriterioDeEvaluacion {

    @Column(name = "categorias_requeridas")
    private Integer categoriasRequeridas;

    public Completitud(Integer categoriasRequeridas) {
        this.categoriasRequeridas = categoriasRequeridas;
    }

    @Override
    public boolean aplicaA(EventoIncentivo evento) {
        return evento.getCategorias() != null;
    }

    @Override
    public boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento) {
        return false;
    }

    @Override
    public boolean progresa(ContextoProgreso contexto, EventoIncentivo evento) {
        return evento.getCategorias() != null
                && contexto.getCategoriasContadas().size() < categoriasRequeridas;
    }

    @Override
    public int calcularNuevoProgreso(ContextoProgreso contexto, EventoIncentivo evento) {
        // Como el contexto ya tiene la lista actualizada sin duplicados,
        // el progreso es simplemente el tamaño de esa lista.
        return contexto.getCategoriasContadas().size();
    }
}
