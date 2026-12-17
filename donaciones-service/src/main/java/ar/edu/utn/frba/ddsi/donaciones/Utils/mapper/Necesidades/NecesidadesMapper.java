package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades;

import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadResumenDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.NecesidadesResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class NecesidadesMapper {

    private EtapaNecesidadMapper etapaNecesidadMapper;

    public NecesidadesMapper(EtapaNecesidadMapper etapaNecesidadMapper) {
        this.etapaNecesidadMapper = etapaNecesidadMapper;
    }

    public NecesidadesResponseDTO toDTO(Necesidad necesidad) {
        if (necesidad == null) return null;
        return new NecesidadesResponseDTO(
                necesidad.getId(),
                necesidad.getSubcategoria().getNombre(),
                necesidad.getTipo(),
                necesidad.getDescripcion(),
                necesidad.getCantidadSolicitada(),
                necesidad.getFechaCreacion(),
                etapaNecesidadMapper.toDTOList(necesidad.getEtapas()));
    }

    public List<NecesidadResumenDTO> toResumenDTOList(List<Necesidad> necesidades) {
        return necesidades.stream().map(this::toResumenDTO).toList();
    }

    public NecesidadResumenDTO toResumenDTO(Necesidad necesidad) {
        return new NecesidadResumenDTO(
                necesidad.getId(),
                necesidad.getTipo(),
                necesidad.getDescripcion(),
                necesidad.getSubcategoria().getNombre(),
                necesidad.getCantidadSolicitada());
    }
}
