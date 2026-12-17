package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;

/**
 * Cuerpo de POST /auth/users: el alta de una cuenta cuya contraseña genera el servicio, para los
 * registros que inicia un administrador.
 */
public record RegistroTemporalRequestDTO(String email, RolUsuario rol) {}
