package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Direccion;
import org.springframework.stereotype.Component;

@Component
public class DireccionMapper {

    public Direccion toEntity(DireccionDTO dto) {

        if (dto == null) {
            return null;
        }

        Direccion direccion =
                new Direccion(
                        null,
                        dto.calle(),
                        dto.altura(),
                        dto.ciudad(),
                        dto.provincia(),
                        dto.latitud(),
                        dto.longitud());
        return direccion;
    }

    public DireccionDTO toDTO(Direccion direccion) {

        if (direccion == null) {
            return null;
        }

        return new DireccionDTO(
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getCiudad(),
                direccion.getProvincia(),
                direccion.getLatitud(),
                direccion.getLongitud());
    }
}
