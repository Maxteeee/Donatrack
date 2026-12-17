package ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ActualizarSubcategoriaRequestDTO(
        @NotBlank @NotNull String nombre, @NotNull TipoBien tipo, @NotNull UnidadMedida unidad) {}
