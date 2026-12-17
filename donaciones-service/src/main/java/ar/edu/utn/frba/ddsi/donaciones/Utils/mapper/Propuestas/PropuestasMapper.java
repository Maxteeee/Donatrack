package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Propuestas;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.CoincidenciaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.PropuestasResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Coincidencia;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.PropuestaMatchmaking;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PropuestasMapper {

    private final EntidadBeneficiariaMapper entidadBeneficiariaMapper;
    private final RankingsMapper rankingsMapper;

    public PropuestasMapper(
            EntidadBeneficiariaMapper entidadBeneficiariaMapper, RankingsMapper rankingsMapper) {
        this.entidadBeneficiariaMapper = entidadBeneficiariaMapper;
        this.rankingsMapper = rankingsMapper;
    }

    public List<PropuestasResponseDTO> toDTOList(List<PropuestaMatchmaking> propuestas) {
        return propuestas.stream().map(this::toDTO).toList();
    }

    public PropuestasResponseDTO toDTO(PropuestaMatchmaking propuesta) {
        return new PropuestasResponseDTO(
                propuesta.getId(),
                propuesta.getDonacionSegmentada().getId(),
                propuesta.getEstado(),
                toCoincidenciaDTOList(propuesta.getCoincidencias()),
                rankingsMapper.toDTOList(propuesta.getRankings()));
    }

    private List<CoincidenciaResponseDTO> toCoincidenciaDTOList(List<Coincidencia> coincidencias) {
        return coincidencias.stream()
                .filter(c -> c.getCandidatoMatchmaking().getNecesidad().admiteNuevasAsignaciones())
                .map(this::toCoincidenciaDTO)
                .toList();
    }

    private CoincidenciaResponseDTO toCoincidenciaDTO(Coincidencia coincidencia) {
        return new CoincidenciaResponseDTO(
                coincidencia.getCandidatoMatchmaking().getEntidadBeneficiaria().getId(),
                coincidencia.getCandidatoMatchmaking().getNecesidad().getId(),
                coincidencia.getPuntajeTotal());
    }
}
