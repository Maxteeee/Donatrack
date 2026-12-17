package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;

/** Cuerpo enviado a POST /auth/registro del servicio de autenticación. */
public record RegistroRequestDTO(String email, String contrasena, RolUsuario rol) {}
