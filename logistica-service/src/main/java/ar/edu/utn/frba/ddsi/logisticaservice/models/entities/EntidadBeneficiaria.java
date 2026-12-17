package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import dev.morphia.annotations.Embedded;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embedded
public class EntidadBeneficiaria {
    private Long idExterno;
    private Direccion direccion;
}
