package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.CamionResponseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class CamionMapper {

    public Camion toEntity(CamionRequestDTO dto) {
        Camion camion =
                new Camion(dto.patente(), dto.volumen(), dto.altura(), dto.capacidadCarga());
        camion.setId(UUID.randomUUID().toString());
        camion.setChoferId(dto.choferId());
        return camion;
    }

    public CamionResponseDTO toResponseDTO(Camion camion) {
        boolean enRuta = camion.getRutaActualId() != null;
        return new CamionResponseDTO(
                camion.getId(),
                camion.getPatente(),
                camion.getVolumen(),
                camion.getAltura(),
                camion.getCapacidadCarga(),
                camion.getChoferId(),
                enRuta,
                camion.isRutaIniciada());
    }
}
