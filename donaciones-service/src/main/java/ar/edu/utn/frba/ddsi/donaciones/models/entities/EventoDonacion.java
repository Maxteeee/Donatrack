package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class EventoDonacion {
    private EntidadBeneficiaria entidadAsignada;
    private TipoTransicionDonacion tipo;
    private String motivo;
}
