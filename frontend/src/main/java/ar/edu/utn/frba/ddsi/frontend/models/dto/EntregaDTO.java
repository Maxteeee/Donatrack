package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

public record EntregaDTO(
        String id,
        String entidad,
        String direccion,
        List<String> fotos,
        int cantidadDonaciones,
        Double latitud,
        Double longitud,
        Long entidadId,
        List<Long> donacionIds) {
    public EntregaDTO(
            String id,
            String entidad,
            String direccion,
            List<String> fotos,
            int cantidadDonaciones,
            Double latitud,
            Double longitud) {
        this(id, entidad, direccion, fotos, cantidadDonaciones, latitud, longitud, null, List.of());
    }
}
