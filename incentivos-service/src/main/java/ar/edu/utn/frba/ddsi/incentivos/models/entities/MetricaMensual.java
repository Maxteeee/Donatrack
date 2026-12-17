package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.*;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Entity
@Table(name = "metrica_mensual")
public class MetricaMensual {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "periodo")
    private YearMonth periodo;

    @Column(name = "cantidad_misiones")
    private int cantidadMisiones;

    @OneToMany(mappedBy = "metricaMensual", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Donacion> donaciones;

    @Setter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id")
    private Perfil perfil;

    protected MetricaMensual() {}

    public MetricaMensual(YearMonth periodo) {
        this.periodo = periodo;
        this.donaciones = new ArrayList<>();
        this.cantidadMisiones = 0;
    }

    public void agregarDonacion(Donacion donacion) {
        donacion.setMetricaMensual(this);
        this.donaciones.add(donacion);
    }

    public int cantidadDonaciones() {
        return donaciones.size();
    }

    public int cantidadDonacionesExitosas() {
        return (int) donaciones.stream().filter(Donacion::isExitosa).count();
    }

    public void incrementarMisiones() {
        this.cantidadMisiones++;
    }

    public double totalBienes() {
        return donaciones.stream().mapToDouble(Donacion::totalBienes).sum();
    }

    public int cantidadOrganizacionesAyudadas() {
        return (int)
                donaciones.stream()
                        .filter(d -> d.getOrganizacionAyudada() != null)
                        .map(d -> d.getOrganizacionAyudada().getEntidadId())
                        .distinct()
                        .count();
    }
}
