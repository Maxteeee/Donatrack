package ar.edu.utn.frba.ddsi.incentivos.dto.requests;

import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public record RegistrarDonacionRequestDTO(
        Long donacionId, LocalDate fecha, List<BienDTO> bienes, Long donanteId) {
    public double cantidadBienes() {
        return bienes.stream().mapToDouble(BienDTO::cantidad).sum();
    }

    public List<String> categorias() {
        return bienes.stream().map(BienDTO::categoria).filter(Objects::nonNull).distinct().toList();
    }
}
