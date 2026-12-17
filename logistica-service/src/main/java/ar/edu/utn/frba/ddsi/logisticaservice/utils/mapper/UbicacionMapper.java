package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ubicacion;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class UbicacionMapper {
    public UbicacionDTO toResponseDTO(Ubicacion ubicacion) {
        return new UbicacionDTO(
                ubicacion.getCamionId(),
                ubicacion.getLatitud(),
                ubicacion.getLongitud(),
                ubicacion.getTimestamp());
    }

    public List<UbicacionDTO> toResponseDTOList(List<Ubicacion> ubicaciones) {
        return ubicaciones.stream().map(this::toResponseDTO).toList();
    }
}
