package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionSegmentadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.EtapaNecesidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EtapaNecesidad;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class EtapaNecesidadMapper {

    private DonacionSegmentadaMapper donacionSegmentadaMapper;

    public EtapaNecesidadMapper(DonacionSegmentadaMapper donacionSegmentadaMapper) {
        this.donacionSegmentadaMapper = donacionSegmentadaMapper;
    }

    public List<EtapaNecesidadResponseDTO> toDTOList(List<EtapaNecesidad> etapas) {
        if (etapas == null) return null;

        return etapas.stream().map(this::toDTO).toList();
    }

    public EtapaNecesidadResponseDTO toDTO(EtapaNecesidad etapa) {

        if (etapa == null) return null;

        return new EtapaNecesidadResponseDTO(
                etapa.getFechaInicio(),
                etapa.getFechaFin(),
                etapa.getCantidadObjetivo(),
                donacionSegmentadaMapper.toSimpleResponseList(etapa.getDonaciones()));
    }
}
