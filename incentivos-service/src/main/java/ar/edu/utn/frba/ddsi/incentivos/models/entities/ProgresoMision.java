package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Entity
@Table(name = "progreso_mision")
public class ProgresoMision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mision_id", referencedColumnName = "id")
    private Mision mision;

    @Column(name = "cantidad_actual", nullable = false)
    private Integer cantidadActual;

    @ElementCollection
    @CollectionTable(
            name = "progreso_mision_categorias",
            joinColumns = @JoinColumn(name = "progreso_mision_id"))
    @Column(name = "categoria")
    private List<String> categoriasContadas;

    @ElementCollection
    @CollectionTable(
            name = "progreso_mision_donaciones",
            joinColumns = @JoinColumn(name = "progreso_mision_id"))
    @Column(name = "donacion_id")
    private List<Long> donacionesContribuyentes;

    @Column(name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "ultima_actualizacion")
    private LocalDate fechaUltimaActualizacion;

    @Column(name = "fecha_completada")
    private LocalDate fechaCompletada;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false)
    private EstadoMision estado;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id")
    private Perfil perfil;

    protected ProgresoMision() {}

    public ProgresoMision(Mision mision) {
        this.mision = mision;
        this.cantidadActual = 0;
        this.categoriasContadas = new ArrayList<>();
        this.donacionesContribuyentes = new ArrayList<>();
        this.estado = EstadoMision.PENDIENTE;
    }

    public boolean estaPendiente() {
        return estado == EstadoMision.PENDIENTE;
    }

    public boolean estaEnCurso() {
        return estado == EstadoMision.EN_CURSO;
    }

    public boolean estaCompleta() {
        return estado == EstadoMision.COMPLETADA;
    }

    public boolean progresar(EventoIncentivo evento) {
        if (!mision.aplicaA(evento)) {
            return false;
        }
        ContextoProgreso contexto = armarContexto();
        if (mision.debeResetear(contexto, evento)) {
            resetear();
            contexto = armarContexto();
        }
        if (mision.progresa(contexto, evento)) {
            acumularProgreso(evento);
        }
        if (mision.estaCompleta(cantidadActual)) {
            completar();
            return true;
        }
        return false;
    }

    public void completar() {
        this.fechaCompletada = this.fechaUltimaActualizacion;
        this.estado = EstadoMision.COMPLETADA;
    }

    public ContextoProgreso armarContexto() {
        return new ContextoProgreso(
                cantidadActual, fechaUltimaActualizacion, new ArrayList<>(categoriasContadas));
    }

    private void acumularProgreso(EventoIncentivo evento) {
        if (estado == EstadoMision.PENDIENTE) estado = EstadoMision.EN_CURSO;
        if (fechaInicio == null) this.fechaInicio = evento.getFecha();
        fechaUltimaActualizacion = evento.getFecha();
        donacionesContribuyentes.add(evento.getDonacionId());
        if (evento.getCategorias() != null) {
            evento.getCategorias().stream()
                    .filter(c -> !categoriasContadas.contains(c))
                    .forEach(categoriasContadas::add);
        }
        ContextoProgreso contextoActual = armarContexto();
        this.cantidadActual = mision.getCriterio().calcularNuevoProgreso(contextoActual, evento);
    }

    private void resetear() {
        cantidadActual = 0;
        categoriasContadas.clear();
        donacionesContribuyentes.clear();
    }
}
