package ar.edu.utn.frba.ddsi.frontend.models.dto;

public record AuthResponseDTO(
        String accessToken, String refreshToken, Long expiresIn, UsuarioDTO usuario) {}
