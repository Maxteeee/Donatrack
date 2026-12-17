package ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada;

import java.time.LocalDate;

public record DonacionDepositoResponseDTO(
        Long id,
        String donante,
        String articulo,
        Double cantidad,
        LocalDate fechaVencimiento,
        String estado,
        Long entidadAsignadaId,
        String entidadAsignada,
        boolean esDestacada,
        LocalDate fecha) {}
