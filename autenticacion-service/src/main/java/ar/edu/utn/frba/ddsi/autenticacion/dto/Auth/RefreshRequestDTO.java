package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequestDTO(@NotBlank String refreshToken) {}
