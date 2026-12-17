package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.RecuperarPasswordResponseDTO;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import org.springframework.stereotype.Service;

@Service
public class RecuperacionPasswordService {

    private static final int BYTES_TOKEN = 32;
    private static final Duration VALIDEZ = Duration.ofMinutes(15);

    private final SecureRandom secureRandom = new SecureRandom();

    public RecuperarPasswordResponseDTO generarToken(String email) {
        byte[] bytes = new byte[BYTES_TOKEN];
        secureRandom.nextBytes(bytes);

        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant expiraEn = Instant.now().plus(VALIDEZ);

        return new RecuperarPasswordResponseDTO(token, expiraEn);
    }
}
