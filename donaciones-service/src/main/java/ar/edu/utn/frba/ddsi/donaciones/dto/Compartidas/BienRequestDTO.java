package ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

public record BienRequestDTO(
        @NotBlank(message = "El nombre del bien es obligatorio") String nombre,
        @NotBlank(message = "La descripción es obligatoria") String descripcion,
        @Positive(message = "La cantidad debe ser mayor a 0")
                @NotNull(message = "La cantidad es obligatoria")
                Double cantidad,
        @Positive(message = "Seleccioná una subcategoría válida")
                @NotNull(message = "Seleccioná una subcategoría")
                Long subCategoriaId,
        Boolean usado,
        LocalDate fechaVencimiento,
        String foto,
        @Positive(message = "El peso debe ser mayor a 0")
                @NotNull(message = "El peso es obligatorio")
                Double pesoKg,
        @Positive(message = "El volumen debe ser mayor a 0")
                @NotNull(message = "El volumen es obligatorio")
                Double volumenM3) {}
