package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDate;

/** Datos públicos del aporte destacado, sin información personal del donante. */
public record DonacionDestacadaResponseDTO(
        Long id, String titulo, String categoria, String entidad, LocalDate fecha) {}
