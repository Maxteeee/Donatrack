package ar.edu.utn.frba.ddsi.frontend.models.dto;

/** Respuesta de POST /auth/registro con el identificador del usuario recién creado. */
public record RegistroResponseDTO(Long usuarioAuthId) {}
