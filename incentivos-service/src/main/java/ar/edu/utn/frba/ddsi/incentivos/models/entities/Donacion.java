package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;

@Getter
@Entity
@Table(name = "donacion")
public class Donacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_donacion_externo", nullable = false)
    private Long idDonacionExterno;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @Column(name = "id_donante_externo", nullable = false)
    private Long idDonanteExterno;

    @Column(name = "exitosa", nullable = false)
    private boolean exitosa;

    @OneToMany(mappedBy = "donacion", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Bien> bienes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "metrica_mensual_id")
    private MetricaMensual metricaMensual;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "organizacion_id", referencedColumnName = "id")
    private OrganizacionAyudada organizacionAyudada;

    protected Donacion() {}

    public Donacion(
            Long idDonacionExterno, LocalDate fecha, List<Bien> bienes, Long idDonanteExterno) {
        this.idDonacionExterno = idDonacionExterno;
        this.fecha = fecha;
        this.bienes = bienes;
        this.idDonanteExterno = idDonanteExterno;
        this.exitosa = false;
        this.organizacionAyudada = null; // null hasta confirmar
        if (bienes != null) {
            bienes.forEach(b -> b.setDonacion(this));
        }
    }

    public void marcarExitosa(Long entidadId, LocalDate fecha) {
        this.exitosa = true;
        this.organizacionAyudada = new OrganizacionAyudada(entidadId, fecha);
    }

    public double totalBienes() {
        return bienes.stream().mapToDouble(Bien::getCantidad).sum();
    }

    public List<String> categorias() {
        return bienes.stream().map(Bien::getCategoria).distinct().toList();
    }

    void setMetricaMensual(MetricaMensual metricaMensual) {
        this.metricaMensual = metricaMensual;
    }
}
