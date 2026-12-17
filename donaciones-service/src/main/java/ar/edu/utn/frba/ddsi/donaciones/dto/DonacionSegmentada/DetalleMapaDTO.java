package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.util.List;

public record DetalleMapaDTO(Long id, List<BienMapa> bienes) {
    public record BienMapa(String nombre, String descripcion, Double cantidad, String unidad) {}
}
