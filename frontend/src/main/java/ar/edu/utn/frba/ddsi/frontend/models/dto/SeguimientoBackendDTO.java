package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

/** Contratos HTTP propios del frontend; no depende de entidades de los servicios. */
public final class SeguimientoBackendDTO {
    private SeguimientoBackendDTO() {}

    public record Segmento(Long id, String descripcion, Long entidadId, String entidadNombre) {}

    public record Evento(
            Long id, Long donacionSegmentadaId, String tipo, OffsetDateTime fecha, String motivo) {}

    public record PaginaEventos(List<Evento> eventos, String siguienteCursor, boolean hayMas) {}

    public record Ubicacion(String camionId, Double latitud, Double longitud, Instant timestamp) {}

    public record Entrega(
            Long id,
            List<Long> donacionIds,
            Long entidadId,
            String direccion,
            Double latitudDestino,
            Double longitudDestino,
            String camionId,
            String patente,
            String rutaId,
            Ubicacion ubicacion) {}

    public record Logistica(List<Entrega> entregas, List<String> avisos) {}
}
