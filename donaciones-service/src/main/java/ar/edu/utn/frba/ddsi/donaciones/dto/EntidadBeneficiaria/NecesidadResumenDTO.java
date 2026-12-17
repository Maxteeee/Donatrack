package ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;

// DTO con campos minimos para la entidad beneficiaria
public record NecesidadResumenDTO(
        Long id,
        TipoNecesidad tipo,
        String descripcion,
        String subCategoria,
        double cantidadSolicitada) {}
