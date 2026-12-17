package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDate;
import java.util.List;

public record DonacionDonanteResponseDTO(
        Long id,
        String descripcion,
        String categoria,
        String estado,
        String entidadDestino,
        LocalDate fecha,
        String subCategoria,
        List<BienDonanteResponseDTO> bienes) {
    public DonacionDonanteResponseDTO(
            Long id,
            String descripcion,
            String categoria,
            String estado,
            String entidadDestino,
            LocalDate fecha) {
        this(id, descripcion, categoria, estado, entidadDestino, fecha, null, List.of());
    }

    public record BienDonanteResponseDTO(
            String nombre, Double cantidad, String unidad, String descripcion, String foto) {}
}
