package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import java.time.LocalDate;
import java.util.List;

public record DonacionDTO(
        Long id,
        String descripcion,
        String categoria,
        EstadoDonacion estado,
        String entidadDestino,
        LocalDate fecha,
        String subCategoria,
        List<BienDonacionDTO> bienes,
        List<String> fotosEntrega) {
    public DonacionDTO(
            Long id,
            String descripcion,
            String categoria,
            EstadoDonacion estado,
            String entidadDestino,
            LocalDate fecha) {
        this(id, descripcion, categoria, estado, entidadDestino, fecha, null, List.of(), List.of());
    }

    public DonacionDTO conFotosEntrega(List<String> fotos) {
        return new DonacionDTO(
                id,
                descripcion,
                categoria,
                estado,
                entidadDestino,
                fecha,
                subCategoria,
                bienes,
                fotos);
    }

    public record BienDonacionDTO(
            String nombre, Double cantidad, String unidad, String descripcion, String foto) {}
}
