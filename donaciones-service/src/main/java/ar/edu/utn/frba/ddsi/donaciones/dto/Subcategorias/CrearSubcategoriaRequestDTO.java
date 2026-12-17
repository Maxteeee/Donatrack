package ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CrearSubcategoriaRequestDTO(
        @NotBlank @NotNull String nombre,
        @NotNull @Positive Long categoriaId,
        @NotNull TipoBien tipo,
        @NotNull UnidadMedida unidad) {}
