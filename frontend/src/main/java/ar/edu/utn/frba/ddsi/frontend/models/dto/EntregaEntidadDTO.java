package ar.edu.utn.frba.ddsi.frontend.models.dto;

import java.util.List;

/** Entrega de Logística con destino a una entidad beneficiaria. */
public record EntregaEntidadDTO(
        Long id, String estado, List<Long> donacionIds, List<String> fotos) {}
