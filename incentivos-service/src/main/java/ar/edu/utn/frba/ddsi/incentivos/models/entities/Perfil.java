package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "perfil")
public class Perfil {

    @Column(name = "importacion_clave", unique = true, length = 100)
    private String importacionClave;

    @Column(name = "importacion_huella", length = 64)
    private String importacionHuella;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "donante_id", nullable = false)
    private Long donanteId;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "insignias_visibles")
    private Boolean insigniasVisibles;

    @Column(name = "total_donaciones")
    private int totalDonaciones;

    @Column(name = "total_donaciones_exitosas")
    private int totalDonacionesExitosas;

    @Column(name = "total_bienes_donados")
    private double totalBienesDonados;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id", referencedColumnName = "id")
    private Categoria categoria;

    @OneToMany(mappedBy = "perfil", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProgresoMision> progresosMisiones;

    @ManyToMany
    @JoinTable(
            name = "insignia_obtenida",
            joinColumns = @JoinColumn(name = "perfil_id"),
            inverseJoinColumns = @JoinColumn(name = "insignia_id"),
            uniqueConstraints = @UniqueConstraint(columnNames = {"perfil_id", "insignia_id"}))
    private List<Insignia> insignias;

    @OneToMany(mappedBy = "perfil", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrganizacionAyudada> organizacionesAyudadas;

    @OneToMany(mappedBy = "perfil", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MetricaMensual> metricasMensuales;

    protected Perfil() {}

    public Perfil(Long donanteId, Categoria categoria, String nombre) {
        this.donanteId = donanteId;
        this.nombre = nombre;
        this.categoria = categoria;
        this.progresosMisiones = new ArrayList<>();
        this.insignias = new ArrayList<>();
        this.organizacionesAyudadas = new ArrayList<>();
        this.metricasMensuales = new ArrayList<>();
        this.totalDonaciones = 0;
        this.totalDonacionesExitosas = 0;
        this.totalBienesDonados = 0;

        Mision mision = categoria.obtenerSiguienteMision(null);
        if (mision == null) {
            throw new RuntimeException("No se puede obtener una mision"); // checkear tipo de exc
        }
        agregarProgreso(new ProgresoMision(mision));
    }

    public boolean tieneDonacion(Long donacionId) {
        return buscarDonacion(donacionId) != null;
    }

    public void registrar(Donacion donacion) {
        obtenerOCrearMetrica(YearMonth.from(donacion.getFecha())).agregarDonacion(donacion);
        totalDonaciones++;
        totalBienesDonados += donacion.totalBienes();
    }

    public void confirmar(Long donacionId, Long entidadId, LocalDate fecha) {
        Donacion donacion = buscarDonacion(donacionId);
        // Solo una nueva confirmación de una donación registrada genera progreso.
        if (donacion == null || donacion.isExitosa()) return;

        donacion.marcarExitosa(entidadId, fecha);
        totalDonacionesExitosas++;
        registrarOrganizacionSiNueva(entidadId, fecha);

        ProgresoMision misionEnDesarrollo = getMisionEnDesarrollo();
        if (misionEnDesarrollo == null) return;

        EventoIncentivo evento =
                new EventoIncentivo(donacionId, fecha, null, null, TipoEvento.DONACION_EXITOSA);

        boolean seCompleto = misionEnDesarrollo.progresar(evento);
        if (seCompleto) {
            avanzarMision(misionEnDesarrollo.getMision());
        }
    }

    public void completarMisionActual() {
        ProgresoMision misionEnDesarrollo = getMisionEnDesarrollo();
        if (misionEnDesarrollo == null) return;
        Mision misionCompletada = misionEnDesarrollo.getMision();
        misionEnDesarrollo.completar();
        avanzarMision(misionCompletada);
    }

    public ProgresoMision getMisionEnDesarrollo() {
        return progresosMisiones.stream().filter(pm -> !pm.estaCompleta()).findFirst().orElse(null);
    }

    public int getCantidadOrganizacionesAyudadas() {
        return organizacionesAyudadas.size();
    }

    public MetricaMensual getMetricaPeriodoActual() {
        return obtenerOCrearMetrica(YearMonth.now());
    }

    public MetricaMensual getMetricaPeriodoAnterior() {
        return obtenerOCrearMetrica(YearMonth.now().minusMonths(1));
    }

    public List<MetricaMensual> getMetricasMensuales() {
        return Collections.unmodifiableList(metricasMensuales);
    }

    public List<ProgresoMision> getMisionesCompletadas() {
        return progresosMisiones.stream().filter(ProgresoMision::estaCompleta).toList();
    }

    private MetricaMensual obtenerOCrearMetrica(YearMonth periodo) {
        return metricasMensuales.stream()
                .filter(m -> m.getPeriodo().equals(periodo))
                .findFirst()
                .orElseGet(
                        () -> {
                            MetricaMensual nueva = new MetricaMensual(periodo);
                            nueva.setPerfil(this);
                            metricasMensuales.add(nueva);
                            return nueva;
                        });
    }

    private void registrarOrganizacionSiNueva(Long entidadId, LocalDate fecha) {
        boolean yaRegistrada =
                organizacionesAyudadas.stream().anyMatch(o -> o.getEntidadId().equals(entidadId));
        if (!yaRegistrada) {
            OrganizacionAyudada organizacion = new OrganizacionAyudada(entidadId, fecha);
            organizacion.setPerfil(this);
            organizacionesAyudadas.add(organizacion);
        }
    }

    public void avanzarMision(Mision misionCompletada) {
        Mision siguienteMision = categoria.obtenerSiguienteMision(misionCompletada);
        if (siguienteMision != null) {
            agregarProgreso(new ProgresoMision(siguienteMision));
            return;
        }

        Categoria siguienteCategoria = categoria.getSiguienteCategoria();
        if (siguienteCategoria == null) {
            return;
        }

        this.categoria = siguienteCategoria;
        Mision primeraMisionNuevaCat = this.categoria.obtenerSiguienteMision(null);
        if (primeraMisionNuevaCat != null) {
            agregarProgreso(new ProgresoMision(primeraMisionNuevaCat));
        }
    }

    private void agregarProgreso(ProgresoMision progreso) {
        progreso.setPerfil(this);
        progresosMisiones.add(progreso);
    }

    private Donacion buscarDonacion(Long donacionId) {
        return metricasMensuales.stream()
                .flatMap(m -> m.getDonaciones().stream())
                .filter(d -> Objects.equals(d.getIdDonacionExterno(), donacionId))
                .findFirst()
                .orElse(null);
    }
}
