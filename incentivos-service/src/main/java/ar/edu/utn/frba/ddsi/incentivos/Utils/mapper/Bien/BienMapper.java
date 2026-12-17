package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Bien;

import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Bien;
import org.springframework.stereotype.Component;

@Component
public class BienMapper {

    public Bien toEntity(BienDTO dto) {
        return new Bien(
                null, dto.nombre(), dto.cantidad(), dto.categoria(), dto.subcategoria(), null);
    }
}
