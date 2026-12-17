package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
@Entity
@Table(name = "representante")
public class Representante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "representante_id")
    private List<MedioDeContacto> mediosDeContacto;

    @Column(name = "usuario_auth_id")
    private Long usuarioAuthId;

    public Representante(List<MedioDeContacto> mediosDeContacto) {
        if (mediosDeContacto == null || mediosDeContacto.isEmpty()) {
            throw new BusinessRuleException("El representante debe tener medios de contacto");
        }

        long defaultCount = mediosDeContacto.stream().filter(MedioDeContacto::isEsDefault).count();
        if (defaultCount != 1) {
            throw new BusinessRuleException(
                    "El representante debe tener exactamente un medio de contacto por defecto");
        }

        this.mediosDeContacto = new ArrayList<>(mediosDeContacto);
    }

    public MedioDeContacto getMedioPreferido() {
        return mediosDeContacto.stream()
                .filter(MedioDeContacto::isEsDefault)
                .findFirst()
                .orElseThrow(
                        () ->
                                new BusinessRuleException(
                                        "No hay medio de contacto preferido configurado"));
    }
}
