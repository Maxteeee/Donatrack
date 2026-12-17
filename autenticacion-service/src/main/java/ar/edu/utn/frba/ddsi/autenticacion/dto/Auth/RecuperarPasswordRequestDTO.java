package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RecuperarPasswordRequestDTO(@NotBlank @Email String email) {}
