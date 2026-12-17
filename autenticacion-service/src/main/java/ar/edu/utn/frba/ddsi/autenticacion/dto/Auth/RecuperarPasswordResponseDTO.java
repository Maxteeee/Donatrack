package ar.edu.utn.frba.ddsi.autenticacion.dto.Auth;

import java.time.Instant;

public record RecuperarPasswordResponseDTO(String tokenRecuperacion, Instant expiraEn) {}
