package ar.edu.utn.frba.ddsi.frontend.models.dto;

/** Respuesta del servicio de autenticación ante un login o un refresh. */
public record TokenResponseDTO(String accessToken, String refreshToken) {}
