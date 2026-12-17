package ar.edu.utn.frba.ddsi.frontend.models.dto;

/** Cuerpo de error que devuelve el servicio de autenticación. */
public record ErrorResponseDTO(String error, String message) {}
