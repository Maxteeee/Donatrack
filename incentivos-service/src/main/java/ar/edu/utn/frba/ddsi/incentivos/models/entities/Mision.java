package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.CriterioDeEvaluacion;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "mision")
public class Mision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "cantidad_objetivo")
    private Integer cantidadObjetivo;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "insignia_id", referencedColumnName = "id")
    private Insignia insignia;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "criterio_id")
    private CriterioDeEvaluacion criterio;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    protected Mision() {}

    public Mision(
            String nombre,
            String descripcion,
            Integer cantidadObjetivo,
            Insignia insignia,
            CriterioDeEvaluacion criterio) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.cantidadObjetivo = cantidadObjetivo;
        this.insignia = insignia;
        this.criterio = criterio;
    }

    public Boolean aplicaA(EventoIncentivo evento) {
        return criterio.aplicaA(evento);
    }

    public Boolean debeResetear(ContextoProgreso contexto, EventoIncentivo evento) {
        return criterio.debeResetear(contexto, evento);
    }

    public Boolean progresa(ContextoProgreso contexto, EventoIncentivo evento) {
        return criterio.progresa(contexto, evento);
    }

    public Boolean estaCompleta(int cantidadActual) {
        return cantidadActual >= cantidadObjetivo;
    }
}
