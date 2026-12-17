package ar.edu.utn.frba.ddsi.frontend.models.dto;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;

/** Usuario devuelto por GET /auth/user del servicio de autenticación. */
public record UsuarioResponseDTO(Long id, String email, RolUsuario rol) {}
