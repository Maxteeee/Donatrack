package ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Propuestas;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.ElementoRankingResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.RankingResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ElementoRanking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class RankingsMapper {

    private final EntidadBeneficiariaMapper entidadBeneficiariaMapper;

    public RankingsMapper(EntidadBeneficiariaMapper entidadBeneficiariaMapper) {
        this.entidadBeneficiariaMapper = entidadBeneficiariaMapper;
    }

    public List<RankingResponseDTO> toDTOList(List<Ranking> rankings) {
        return rankings.stream().map(this::toDTO).toList();
    }

    public RankingResponseDTO toDTO(Ranking ranking) {
        return new RankingResponseDTO(
                ranking.getAlgoritmo(), toDTOElementoList(ranking.getEntradas()));
    }

    private List<ElementoRankingResponseDTO> toDTOElementoList(List<ElementoRanking> elementos) {
        return elementos.stream()
                .filter(e -> e.getNecesidad().admiteNuevasAsignaciones())
                .map(this::toDTOElemento)
                .toList();
    }

    private ElementoRankingResponseDTO toDTOElemento(ElementoRanking elemento) {
        return new ElementoRankingResponseDTO(
                elemento.getPosicion(),
                elemento.getPuntaje(),
                entidadBeneficiariaMapper.toResponseResumen(elemento.getEntidadBeneficiaria()),
                elemento.getNecesidad().getId());
    }
}
