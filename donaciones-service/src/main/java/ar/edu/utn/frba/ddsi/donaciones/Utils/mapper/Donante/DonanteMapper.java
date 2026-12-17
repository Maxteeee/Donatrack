package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.DonanteDetalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteHumano;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteJuridico;
import org.springframework.stereotype.Component;

@Component
public class DonanteMapper {

    private final DonanteHumanoMapper humanoMapper;
    private final DonanteJuridicoMapper juridicoMapper;

    public DonanteMapper(DonanteHumanoMapper humanoMapper, DonanteJuridicoMapper juridicoMapper) {
        this.humanoMapper = humanoMapper;
        this.juridicoMapper = juridicoMapper;
    }

    public DonanteDetalleDTO toResponse(Donante donante) {

        if (donante instanceof DonanteHumano humano) {
            return humanoMapper.toResponse(humano);
        }

        if (donante instanceof DonanteJuridico juridico) {
            return juridicoMapper.toResponse(juridico);
        }

        throw new IllegalArgumentException("Tipo de donante no soportado");
    }
}
