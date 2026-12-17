package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.ActualizarEstadoDonacionResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.CambioEstado;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CambioEstadoMapper {

    public ActualizarEstadoDonacionResponseDTO toResponse(CambioEstado cambio) {

        return new ActualizarEstadoDonacionResponseDTO(
                cambio.getEstadoAnterior(),
                cambio.getEstadoNuevo(),
                cambio.getFecha(),
                cambio.getMotivo());
    }

    public List<ActualizarEstadoDonacionResponseDTO> toResponseList(List<CambioEstado> cambios) {

        if (cambios == null) {
            return new ArrayList<>();
        }

        return cambios.stream().map(this::toResponse).toList();
    }
}
