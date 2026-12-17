package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Vencida;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "etapa_necesidad")
public class EtapaNecesidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "fecha_inicio")
    private LocalDate fechaInicio;

    @Column(name = "fecha_fin")
    private LocalDate fechaFin;

    @Column(name = "cantidad_objetivo")
    private double cantidadObjetivo;

    @OneToMany
    @JoinColumn(name = "etapa_necesidad_id")
    private List<DonacionSegmentada> donaciones;

    public EtapaNecesidad(LocalDate fechaInicio, LocalDate fechaFin, double cantidadObjetivo) {

        if (cantidadObjetivo <= 0) {
            throw new BusinessRuleException(
                    "Una etapa de necesidad no puede tener una cantidad objetivo menor o igual a cero");
        }

        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.cantidadObjetivo = cantidadObjetivo;
        this.donaciones = new ArrayList<>();
    }

    public void agregarDonacion(DonacionSegmentada donacion) {
        donaciones.add(donacion);
    }

    public double getCantidadRecibida() {
        return donaciones.stream()
                .filter(d -> d.getEstadoActual() instanceof Entregada)
                .mapToDouble(DonacionSegmentada::getCantidadTotal)
                .sum();
    }

    public double getCantidadComprometida() {
        return donaciones.stream()
                .filter(d -> !(d.getEstadoActual() instanceof Vencida))
                .mapToDouble(DonacionSegmentada::getCantidadTotal)
                .sum();
    }

    public boolean admiteNuevasAsignaciones() {
        return getCantidadComprometida() < cantidadObjetivo;
    }

    public boolean estaSatisfecha() {
        return getCantidadRecibida() >= cantidadObjetivo;
    }

    public double cantidadFaltante() {
        return this.cantidadObjetivo - this.getCantidadRecibida();
    }

    public double contarDonacionesDesde(LocalDate desde) {
        return donaciones.stream().filter(d -> !d.getFecha().isBefore(desde)).count();
    }
}
