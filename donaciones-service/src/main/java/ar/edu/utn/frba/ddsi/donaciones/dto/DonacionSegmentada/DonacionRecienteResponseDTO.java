package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDate;

/**
 * Donación reciente para la landing pública: solo qué se donó, a qué entidad y cuándo, sin datos
 * del donante.
 */
public record DonacionRecienteResponseDTO(
        Long id, String titulo, String categoria, String entidad, LocalDate fecha) {}
