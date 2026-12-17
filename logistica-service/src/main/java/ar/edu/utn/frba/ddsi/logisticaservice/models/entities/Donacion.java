package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import dev.morphia.annotations.Embedded;
import dev.morphia.annotations.Transient;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Embedded
public class Donacion {
    private Long donacionId;

    @Transient private EntidadBeneficiaria entidadBeneficiaria;

    private Double cantidadTotalBienes;
    Double pesoKg;
    Double volumenM3;
}
