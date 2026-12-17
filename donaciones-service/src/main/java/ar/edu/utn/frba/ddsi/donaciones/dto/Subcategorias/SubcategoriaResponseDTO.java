package ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;

public record SubcategoriaResponseDTO(
        Long id,
        String nombre,
        Long categoriaId,
        String categoriaNombre,
        TipoBien tipo,
        UnidadMedida unidad) {}
