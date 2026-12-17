package ar.edu.utn.frba.ddsi.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import javax.crypto.SecretKey;

/**
 * Valida tokens JWT de forma stateless (sin consultar la base de datos).
 *
 * <p>Rechaza: firma inválida, token expirado, token basura y tokens de tipo refresh usados como si
 * fueran de acceso.
 */
public class JwtTokenValidator {

    private static final String CLAIM_TYPE = "type";
    private static final String TIPO_REFRESH = "refresh";

    private final SecretKey key;

    public JwtTokenValidator(JwtProperties jwtProperties) {
        this.key = Keys.hmacShaKeyFor(jwtProperties.secret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Valida el token y, si es válido, devuelve el usuario autenticado que representa.
     *
     * @return el usuario si el token es un access token válido; {@link Optional#empty()} en
     *     cualquier otro caso (firma inválida, expirado, refresh token, etc.)
     */
    public Optional<UsuarioAutenticado> validar(String token) {
        try {
            Claims claims =
                    Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();

            // Un refresh token nunca puede usarse como access token.
            if (TIPO_REFRESH.equalsIgnoreCase(claims.get(CLAIM_TYPE, String.class))) {
                return Optional.empty();
            }

            Long id = idDesdeSubject(claims);
            String rol = claims.get("rol", String.class);
            if (id == null || rol == null) {
                return Optional.empty();
            }

            List<String> permisos = permisosDesde(claims);
            return Optional.of(new UsuarioAutenticado(id, rol, permisos));

        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private Long idDesdeSubject(Claims claims) {
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException | NullPointerException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> permisosDesde(Claims claims) {
        List<String> permisos = claims.get("permisos", List.class);
        return permisos == null ? List.of() : permisos;
    }
}
