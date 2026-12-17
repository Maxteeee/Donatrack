package ar.edu.utn.frba.ddsi.frontend.models.dto;

public record RefreshResponseDTO(String accessToken, String refreshToken, Long expiresIn) {}
