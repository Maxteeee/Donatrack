package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.time.Instant;
import java.util.List;

public record SeguimientoMapaDTO(
        List<Camion> camiones,
        List<Destino> destinos,
        int entregasActivas,
        boolean logisticaDisponible,
        List<String> avisos,
        PaginaHistorial historial) {
    public record Camion(
            String id,
            String patente,
            List<String> donaciones,
            List<Long> entidadIds,
            Double latitud,
            Double longitud,
            Instant ultimaActualizacion) {}

    public record Destino(
            Long id, String nombre, String direccion, Double latitud, Double longitud) {}

    public record PaginaHistorial(
            List<SeguimientoEventoDTO> eventos, String siguienteCursor, boolean hayMas) {}

    public static SeguimientoMapaDTO error(String mensaje) {
        return new SeguimientoMapaDTO(List.of(), List.of(), 0, false, List.of(mensaje), null);
    }
}
