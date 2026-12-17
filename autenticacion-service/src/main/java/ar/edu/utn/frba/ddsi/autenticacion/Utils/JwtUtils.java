package ar.edu.utn.frba.ddsi.autenticacion.Utils;

import ar.edu.utn.frba.ddsi.autenticacion.config.JwtProperties;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.UnauthorizedException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtUtils {

    public static final String CLAIM_ROL = "rol";
    public static final String CLAIM_PERMISOS = "permisos";
    public static final String CLAIM_TYPE = "type";
    public static final String TIPO_REFRESH = "refresh";

    private static final String ISSUER = "autenticacion-service";

    private final JwtProperties properties;
    private final SecretKey key;

    public JwtUtils(JwtProperties properties) {
        this.properties = properties;
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
    }

    public String generarAccessToken(Usuario usuario) {
        Instant ahora = Instant.now();

        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .issuer(ISSUER)
                .issuedAt(Date.from(ahora))
                .expiration(
                        Date.from(
                                ahora.plus(
                                        properties.accessTokenExpirationMinutes(),
                                        ChronoUnit.MINUTES)))
                .claim(CLAIM_ROL, usuario.getRol().name())
                .claim(CLAIM_PERMISOS, usuario.getPermisos().stream().map(Enum::name).toList())
                .signWith(key)
                .compact();
    }

    public RefreshTokenEmitido generarRefreshToken(Usuario usuario) {
        Instant ahora = Instant.now();
        Instant expiraEn = ahora.plus(properties.refreshTokenExpirationDays(), ChronoUnit.DAYS);
        String jti = UUID.randomUUID().toString();

        String token =
                Jwts.builder()
                        .subject(String.valueOf(usuario.getId()))
                        .id(jti)
                        .issuer(ISSUER)
                        .issuedAt(Date.from(ahora))
                        .expiration(Date.from(expiraEn))
                        .claim(CLAIM_TYPE, TIPO_REFRESH)
                        .signWith(key)
                        .compact();

        return new RefreshTokenEmitido(token, jti, expiraEn);
    }

    public Claims parsearClaims(String token) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException e) {
            throw new UnauthorizedException("El token proporcionado no es valido");
        }
    }

    public boolean validarToken(String token) {
        try {
            parsearClaims(token);
            return true;
        } catch (UnauthorizedException e) {
            return false;
        }
    }

    public boolean esDeTipoRefresh(Claims claims) {
        return TIPO_REFRESH.equals(claims.get(CLAIM_TYPE, String.class));
    }

    public Long subjectId(Claims claims) {
        try {
            return Long.valueOf(claims.getSubject());
        } catch (NumberFormatException | NullPointerException e) {
            throw new UnauthorizedException("El token no identifica a un usuario valido");
        }
    }

    public String jti(Claims claims) {
        return claims.getId();
    }

    public record RefreshTokenEmitido(String token, String jti, Instant expiraEn) {}
}
