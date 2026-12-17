package ar.edu.utn.frba.ddsi.incentivos.models.entities;

import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "organizacion_ayudada")
public class OrganizacionAyudada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "entidad_id", nullable = false)
    private Long entidadId;

    @Column(name = "fecha_primera_donacion")
    private LocalDate fechaPrimeraDonacion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "perfil_id")
    private Perfil perfil;

    protected OrganizacionAyudada() {}

    public OrganizacionAyudada(Long entidadId, LocalDate fechaPrimeraDonacion) {
        this.entidadId = entidadId;
        this.fechaPrimeraDonacion = fechaPrimeraDonacion;
    }
}
