package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Alta de una cuenta creada por un administrador, en la que la contraseña la genera el servicio y
 * no el solicitante. El alta publica (POST /auth/registro) en cambio exige que el cliente elija la
 * contraseña.
 */
public record RegistroTemporalRequestDTO(@NotBlank @Email String email, @NotNull RolUsuario rol) {}
