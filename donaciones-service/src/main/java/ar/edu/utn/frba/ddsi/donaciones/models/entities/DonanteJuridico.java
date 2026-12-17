package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoJuridico;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@DiscriminatorValue("juridico")
public class DonanteJuridico extends Donante {

    @Column(name = "razon_social")
    private String razonSocial;

    @Embedded private Rubro rubro;

    @Enumerated(EnumType.STRING)
    private TipoJuridico tipoJuridico;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "donante_id")
    private List<Representante> representantes;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "direccion_id")
    private Direccion direccion;

    public DonanteJuridico(
            List<MedioDeContacto> mediosDeContacto,
            TipoDocumento tipoDocumento,
            String documento,
            String razonSocial,
            Rubro rubro,
            TipoJuridico tipoJuridico,
            List<Representante> representantes) {

        super(mediosDeContacto, tipoDocumento, documento);

        if (razonSocial == null || razonSocial.isBlank()) {
            throw new BusinessRuleException("El donante juridico debe tener una razon social");
        }
        if (representantes == null || representantes.isEmpty()) {
            throw new BusinessRuleException("La organización debe tener al menos un representante");
        }

        this.razonSocial = razonSocial;
        this.rubro = rubro;
        this.tipoJuridico = tipoJuridico;
        this.representantes = new ArrayList<>(representantes);
    }

    public Optional<Representante> representanteConId(Long id) {
        return representantes.stream().filter(r -> r.getId().equals(id)).findFirst();
    }

    // Metodo validacion agregar un representante
    public void agregarRepresentante(Representante representante) {

        if (representante == null) {
            throw new BusinessRuleException("El representante no puede ser nulo");
        }

        if (this.representantes.contains(representante)) {
            throw new BusinessRuleException("El representante ya existe");
        }

        this.representantes.add(representante);
    }

    // Validacion al eliminar un representante
    public void eliminarRepresentante(Representante representante) {

        if (!this.representantes.contains(representante)) {
            throw new BusinessRuleException("El representante no existe");
        }

        if (this.representantes.size() == 1) {
            throw new BusinessRuleException("El donante debe tener al menos un representante");
        }

        this.representantes.remove(representante);
    }

    @Override
    public String nombre() {
        return razonSocial;
    }
}
