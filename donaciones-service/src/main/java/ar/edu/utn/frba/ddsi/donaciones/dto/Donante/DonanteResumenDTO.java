package ar.edu.utn.frba.ddsi.donaciones.dto.Donante;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;

public record DonanteResumenDTO(
        Long id, String nombre, TipoDocumento tipoDocumento, String documento) {}
