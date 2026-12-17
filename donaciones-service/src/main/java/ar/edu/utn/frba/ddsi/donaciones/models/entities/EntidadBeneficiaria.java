package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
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
@Table(name = "entidad_beneficiaria")
public class EntidadBeneficiaria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, name = "razon_social")
    private String razonSocial;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "direccion_id")
    private Direccion direccion;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "medio_contacto_id")
    private MedioDeContacto telefono;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "entidad_beneficiaria_id")
    private List<Representante> representantes;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_entidad_beneficiaria", nullable = false)
    private TipoEntidadBeneficiaria tipo;

    @OneToMany
    @JoinColumn(name = "entidad_beneficiaria_id")
    private List<Necesidad> necesidades;

    public EntidadBeneficiaria(
            String razonSocial,
            Direccion direccion,
            MedioDeContacto telefono,
            List<Representante> representantes,
            TipoEntidadBeneficiaria tipo) {

        this.razonSocial = razonSocial;
        this.direccion = direccion;
        this.telefono = telefono;
        this.representantes =
                representantes != null ? new ArrayList<>(representantes) : new ArrayList<>();
        this.tipo = tipo;
        this.necesidades = new ArrayList<>();
    }

    public void agregarRepresentante(Representante representante) {
        if (representante == null) {
            throw new BusinessRuleException("El representante no puede ser nulo");
        }

        if (this.representantes.contains(representante)) {
            throw new BusinessRuleException("El representante ya existe");
        }

        this.representantes.add(representante);
    }

    public void registrarNecesidad(Necesidad necesidad) {
        necesidades.add(necesidad);
    }

    public double contarDonacionesDesde(LocalDate desde) {
        return necesidades.stream().mapToDouble(n -> n.contarDonacionesDesde(desde)).sum();
    }

    public boolean eliminarRepresentanteConId(Long repId) {
        if (repId == null) {
            throw new BusinessRuleException("El ID del representante no puede ser nulo");
        }

        // removeIf devuelve true si encontró y eliminó algún elemento de la lista
        return this.representantes.removeIf(r -> repId.equals(r.getId()));
    }

    public boolean tieneNecesidad(Necesidad necesidad) {
        return necesidades.contains(necesidad);
    }
}
