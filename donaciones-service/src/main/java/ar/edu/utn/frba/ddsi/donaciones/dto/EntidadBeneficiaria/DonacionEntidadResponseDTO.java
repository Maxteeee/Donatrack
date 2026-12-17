package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record DonacionEntidadResponseDTO(
        Long id,
        String descripcion,
        String categoria,
        String subcategoria,
        String estado,
        String donante,
        double cantidad,
        UnidadMedida unidad,
        LocalDate fecha,
        LocalDateTime fechaAsignacion) {}
