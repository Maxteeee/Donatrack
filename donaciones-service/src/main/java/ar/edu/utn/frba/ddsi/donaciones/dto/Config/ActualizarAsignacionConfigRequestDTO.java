package ar.edu.utn.frba.ddsi.donaciones.dto.Config;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ActualizarAsignacionConfigRequestDTO(
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double pesoTextual,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double pesoVolumen,
        @NotNull @DecimalMin("0.0") @DecimalMax("1.0") Double pesoTipo,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) Double factorSuavizado,
        @NotNull @Min(1) @Max(100) Integer maxEntidades,
        @NotNull @DecimalMin("0.0") Double puntajeExtraordinaria,
        @NotNull @DecimalMin("0.0") Double puntajeRecurrente) {}
