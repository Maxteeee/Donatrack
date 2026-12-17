package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import java.time.OffsetDateTime;

public record SeguimientoEventoResponseDTO(
        Long id, Long donacionSegmentadaId, String tipo, OffsetDateTime fecha, String motivo) {}
