package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaAsignacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import org.springframework.stereotype.Component;

@Component
public class EntidadBeneficiariaAsignadaMapper {

    public EntidadBeneficiariaAsignacionDTO toDTO(EntidadBeneficiaria entidad) {
        Direccion direccion = entidad.getDireccion();

        return new EntidadBeneficiariaAsignacionDTO(
                entidad.getId(),
                entidad.getRazonSocial(),
                formatearDireccion(direccion),
                direccion.getLatitud(),
                direccion.getLongitud());
    }

    private String formatearDireccion(Direccion direccion) {
        return direccion.getCalle()
                + " "
                + direccion.getNumero()
                + ", "
                + direccion.getNumero()
                + ", "
                + direccion.getCiudad()
                + ", "
                + direccion.getProvincia();
    }
}
