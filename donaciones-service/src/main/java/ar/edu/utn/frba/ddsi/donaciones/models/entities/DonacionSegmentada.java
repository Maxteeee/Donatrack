package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.converters.EstadoDonacionAttributeConverter;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Deposito;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "donacion_segmentada")
public class DonacionSegmentada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategoria_id", nullable = false)
    private SubCategoria subCategoria;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id", nullable = false)
    private Donante donante;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donacion_segmentada_id")
    private List<Bien> bienes;

    @Column(name = "fecha", nullable = false)
    private LocalDate fecha;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donacion_segmentada_id")
    private List<CambioEstado> historial;

    @Convert(converter = EstadoDonacionAttributeConverter.class)
    @Column(name = "estado", nullable = false)
    private EstadoDonacion estadoActual;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donacion_cargada_id", nullable = false)
    private DonacionCargada donacionOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entidad_beneficiaria_id")
    private EntidadBeneficiaria entidadAsignada;

    public DonacionSegmentada(
            SubCategoria subCategoria,
            List<Bien> bienes,
            DonacionCargada donacionOrigen,
            Donante donante) {

        if (subCategoria == null)
            throw new BusinessRuleException("La donacion segmentada debe tener una subcategoria");
        if (bienes == null || bienes.isEmpty())
            throw new BusinessRuleException("Una donación debe tener al menos un bien");
        if (donacionOrigen == null)
            throw new BusinessRuleException(
                    "La donacion segmentada debe tener una donacion origen");
        if (donante == null) throw new BusinessRuleException("La donacion debe tener un donante");

        this.subCategoria = subCategoria;
        this.bienes = new ArrayList<>(bienes);
        this.fecha = LocalDate.now();
        this.historial = new ArrayList<>();
        this.donante = donante;

        this.estadoActual = new Deposito();
        this.donacionOrigen = donacionOrigen;
    }

    @Column(name = "es_destacada", nullable = false, columnDefinition = "boolean default false")
    private boolean esDestacada = false;

    public double getCantidadTotal() {
        return bienes.stream().mapToDouble(Bien::getCantidad).sum();
    }

    public void aplicarEvento(EventoDonacion evento) {
        this.estadoActual.manejar(evento, this);
    }

    public void cambiarEstado(EstadoDonacion nuevoEstado, String motivo) {

        CambioEstado cambio =
                new CambioEstado(
                        null,
                        this.estadoActual.nombre(),
                        nuevoEstado.nombre(),
                        LocalDateTime.now(),
                        motivo);

        this.historial.add(cambio);

        this.estadoActual = nuevoEstado;
    }

    public LocalDate getFechaVencimiento() {
        return bienes.stream()
                .map(Bien::getFechaVencimiento)
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(null);
    }

    public Double getPesoTotalKg() {
        return bienes.stream().mapToDouble(Bien::getPesoTotalKg).sum();
    }

    public Double getVolumenTotalM3() {
        return bienes.stream().mapToDouble(Bien::getVolumenTotalM3).sum();
    }
}
