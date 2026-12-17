package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistroRequestDTO(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 8) String contrasena,
        @NotNull RolUsuario rol) {}
