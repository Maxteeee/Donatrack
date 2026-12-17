package ar.edu.utn.frba.ddsi.incentivos.dto.responses;

import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

@Builder
public record MisionesResponseDTO(List<MisionDTO> misiones) {
    @Builder
    public record MisionDTO(
            String mision,
            String descripcion,
            String insignia,
            boolean completada,
            LocalDate fechaCompletada // null si no está completada
            ) {}
}
