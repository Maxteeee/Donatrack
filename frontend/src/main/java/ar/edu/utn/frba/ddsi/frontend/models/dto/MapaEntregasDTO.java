package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

public record MapaEntregasDTO(List<Destino> destinos, int sinUbicacion, boolean disponible) {
    public record Bien(String nombre, String descripcion, Double cantidad, String unidad) {}

    public record Donacion(Long id, List<Bien> bienes) {}

    public record Entrega(
            String id,
            int cantidadDonaciones,
            List<String> fotos,
            List<Donacion> donaciones,
            boolean detalleDisponible) {}

    public record Destino(
            Long entidadId,
            String entidad,
            String direccion,
            Double latitud,
            Double longitud,
            List<Entrega> entregas) {}
}
