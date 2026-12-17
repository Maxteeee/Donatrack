package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import jakarta.persistence.CascadeType;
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
@Table(name = "donacion_cargada")
public class DonacionCargada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "descripcion")
    private String descripcion;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donacion_cargada_id")
    private List<Bien> bienes;

    @Column(nullable = false, name = "fecha")
    private LocalDate fecha;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donacion_cargada_id")
    private List<DonacionSegmentada> donacionesSegmentadas;

    public DonacionCargada(String descripcion, List<Bien> bienes) {

        if (descripcion == null)
            throw new IllegalArgumentException("La donacion cargada debe tener una descripcion");
        if (bienes == null || bienes.isEmpty())
            throw new IllegalArgumentException("Una donación debe tener al menos un bien");

        this.descripcion = descripcion;
        this.bienes = new ArrayList<>(bienes);
        this.fecha = LocalDate.now();
        this.donacionesSegmentadas = new ArrayList<>();
    }

    public void agregarDonacionesSegmentadas(List<DonacionSegmentada> segmentadas) {
        this.donacionesSegmentadas.addAll(segmentadas);
    }
}
