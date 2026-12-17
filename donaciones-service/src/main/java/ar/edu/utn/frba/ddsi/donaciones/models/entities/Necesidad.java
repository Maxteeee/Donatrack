package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "necesidad")
public class Necesidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_necesidad", nullable = false)
    private TipoNecesidad tipo;

    @Embedded private Periodo periodoNecesidad; // solo recurrente

    @Column(nullable = false, name = "descripcion")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subcategoria_id", nullable = false)
    private SubCategoria subcategoria;

    @Column(nullable = false, name = "cantidad_solicitada")
    private double cantidadSolicitada;

    @Column(nullable = false, name = "fecha_creacion")
    private LocalDate fechaCreacion;

    @Setter(AccessLevel.NONE)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "necesidad_id")
    @OrderBy("fechaInicio ASC, id ASC")
    private List<EtapaNecesidad> etapas;

    public Necesidad(
            TipoNecesidad tipo,
            Periodo periodoNecesidad,
            String descripcion,
            SubCategoria subcategoria,
            double cantidadSolicitada,
            LocalDate fechaCreacion) {

        if (cantidadSolicitada <= 0) {
            throw new BusinessRuleException(
                    "Una necesidad no puede tener una cantidad objetivo menor o igual a cero");
        }

        this.tipo = tipo;
        this.descripcion = descripcion;
        this.subcategoria = subcategoria;
        this.cantidadSolicitada = cantidadSolicitada;
        this.fechaCreacion = fechaCreacion;
        this.etapas = new ArrayList<>();

        validarPeriodo(periodoNecesidad);

        this.periodoNecesidad = periodoNecesidad;

        inicializarPrimeraEtapa();
    }

    public void nuevaDonacion(DonacionSegmentada donacion) {
        getEtapaActual().agregarDonacion(donacion);
    }

    public boolean esDeSubcategoria(SubCategoria subcategoria) {
        return subcategoria == this.subcategoria;
    }

    public boolean necesitaNuevaEtapa() {
        EtapaNecesidad actual = getEtapaActual();
        return tipo == TipoNecesidad.RECURRENTE
                && actual.getFechaFin() != null
                && !LocalDate.now().isBefore(actual.getFechaFin());
    }

    public double contarDonacionesDesde(LocalDate desde) {
        return etapas.stream().mapToDouble(etapa -> etapa.contarDonacionesDesde(desde)).sum();
    }

    // Metodos para el constructor
    private void inicializarPrimeraEtapa() {
        LocalDate inicio = fechaCreacion;
        LocalDate fin;

        if (tipo == TipoNecesidad.RECURRENTE) {
            fin = calcularFinPeriodo(inicio);
        } else {
            fin = null;
        }

        etapas.add(new EtapaNecesidad(inicio, fin, cantidadSolicitada));
    }

    private LocalDate calcularFinPeriodo(LocalDate inicio) {
        return periodoNecesidad.sumarA(inicio);
    }

    // Metodos del dominio
    public void recibir(DonacionSegmentada donacion) {
        validarSubcategoria(donacion);

        getEtapaActual().agregarDonacion(donacion);
    }

    public boolean admiteNuevasAsignaciones() {
        return getEtapaActual().admiteNuevasAsignaciones();
    }

    public boolean estaSatisfecha() {
        return getEtapaActual().estaSatisfecha();
    }

    public EtapaNecesidad getEtapaActual() {
        return etapas.get(etapas.size() - 1);
    }

    // Metodo usado por el scheduler unicamente
    public void crearNuevaEtapa() {

        if (tipo != TipoNecesidad.RECURRENTE) {
            throw new BusinessRuleException("Solo aplica a recurrentes");
        }

        EtapaNecesidad actual = getEtapaActual();

        if (actual.getFechaFin() == null || LocalDate.now().isBefore(actual.getFechaFin())) {
            throw new BusinessRuleException("La etapa actual aún no finalizó");
        }

        LocalDate inicio = getEtapaActual().getFechaFin();
        LocalDate fin = calcularFinPeriodo(inicio);

        etapas.add(new EtapaNecesidad(inicio, fin, cantidadSolicitada));
    }

    // Validaciones
    private void validarSubcategoria(DonacionSegmentada donacion) {
        if (!donacion.getSubCategoria().equals(this.subcategoria)) {
            throw new BusinessRuleException("Subcategoría incompatible");
        }
    }

    private void validarPeriodo(Periodo periodoNecesidad) {
        if (tipo == TipoNecesidad.RECURRENTE && periodoNecesidad == null) {
            throw new BusinessRuleException("Las necesidades recurrentes deben tener un periodo");
        }

        if (tipo == TipoNecesidad.EXTRAORDINARIA && periodoNecesidad != null) {
            throw new BusinessRuleException(
                    "Las necesidades extraordinarias no deben tener periodo");
        }
    }
}
