package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarPasswordRequestDTO(
        @NotBlank String contrasenaActual, @NotBlank @Size(min = 8) String contrasenaNueva) {}
