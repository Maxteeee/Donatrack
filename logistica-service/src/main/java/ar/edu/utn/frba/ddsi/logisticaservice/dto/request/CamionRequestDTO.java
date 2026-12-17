package ar.edu.utn.frba.ddsi.logisticaservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CamionRequestDTO(
        @NotBlank String patente,
        @NotNull @Positive Double volumen,
        @NotNull @Positive Double altura,
        @NotNull @Positive Double capacidadCarga,
        String choferId) {}
