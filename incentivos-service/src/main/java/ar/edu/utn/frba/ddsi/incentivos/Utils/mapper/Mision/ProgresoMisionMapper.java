package ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision;

import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.ProgresoMision;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ProgresoMisionMapper {

    public MisionesResponseDTO toResponseDTO(List<ProgresoMision> progresos) {
        return MisionesResponseDTO.builder()
                .misiones(
                        progresos.stream()
                                .map(
                                        pm ->
                                                toMisionDTO(
                                                        pm.getMision(),
                                                        true,
                                                        pm.getFechaCompletada()))
                                .toList())
                .build();
    }

    public MisionesResponseDTO toResponseDTOPendientes(List<Mision> misiones) {
        return MisionesResponseDTO.builder()
                .misiones(misiones.stream().map(m -> toMisionDTO(m, false, null)).toList())
                .build();
    }

    private MisionesResponseDTO.MisionDTO toMisionDTO(
            Mision mision, boolean completada, LocalDate fechaCompletada) {
        return MisionesResponseDTO.MisionDTO.builder()
                .mision(mision.getNombre())
                .descripcion(mision.getDescripcion())
                .insignia(mision.getInsignia().getTextoDescriptivo())
                .completada(completada)
                .fechaCompletada(fechaCompletada)
                .build();
    }
}
