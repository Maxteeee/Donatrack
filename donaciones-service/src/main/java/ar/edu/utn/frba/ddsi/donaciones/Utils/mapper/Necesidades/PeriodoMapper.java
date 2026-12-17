package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.PeriodoNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Periodo;
import org.springframework.stereotype.Component;

@Component
public class PeriodoMapper {

    public Periodo toEntity(PeriodoNecesidadRequestDTO dto) {
        if (dto == null) return null;
        return new Periodo(dto.tipo(), dto.cantidad());
    }
}
