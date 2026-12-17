package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import jakarta.persistence.Embeddable;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@Embeddable
public class CandidatoMatchmaking {

    @ManyToOne
    @JoinColumn(name = "necesidad_id")
    @EqualsAndHashCode.Include
    private Necesidad necesidad;

    @ManyToOne
    @JoinColumn(name = "entidad_beneficiaria_id")
    @EqualsAndHashCode.Include
    private EntidadBeneficiaria entidadBeneficiaria;
}
