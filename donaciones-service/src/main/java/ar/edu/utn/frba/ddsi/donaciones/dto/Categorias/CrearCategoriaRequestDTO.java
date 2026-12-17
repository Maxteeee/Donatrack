package ar.edu.utn.frba.ddsi.donaciones.dto.Categorias;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CrearCategoriaRequestDTO(@NotBlank @NotNull String nombre) {}
