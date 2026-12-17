package ar.edu.utn.frba.ddsi.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

public class JwtTokenValidatorTest {

    private static final String SECRETO =
            "un-secreto-suficientemente-largo-para-hmac-sha256-1234567890";

    private final JwtTokenValidator validador = new JwtTokenValidator(new JwtProperties(SECRETO));

    @Test
    void tokenValidoDevuelveUsuarioAutenticado() {
        String token =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("42")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("permisos", List.of("donaciones:lectura"))
                                        .issuedAt(new Date(System.currentTimeMillis() - 1000))
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        Optional<UsuarioAutenticado> resultado = validador.validar(token);

        assertTrue(resultado.isPresent());
        assertEquals(42L, resultado.get().id());
        assertEquals("ADMINISTRADOR", resultado.get().rol());
        assertEquals(List.of("donaciones:lectura"), resultado.get().permisos());
    }

    @Test
    void tokenExpiradoSeRechaza() {
        String token =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("42")
                                        .claim("rol", "DONANTE_HUMANO")
                                        .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                        .expiration(new Date(System.currentTimeMillis() - 60_000)));

        assertTrue(validador.validar(token).isEmpty());
    }

    @Test
    void tokenFirmadoConOtroSecretoSeRechaza() {
        String token =
                tokenFirmadoCon(
                        "otro-secreto-completamente-distinto-para-la-prueba-098765",
                        builder ->
                                builder.subject("42")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        assertTrue(validador.validar(token).isEmpty());
    }

    @Test
    void refreshTokenUsadoComoAccessTokenSeRechaza() {
        String token =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("42")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("type", "refresh")
                                        .claim("jti", "abc-123")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        assertTrue(validador.validar(token).isEmpty());
    }

    @Test
    void tokenBasuraSeRechaza() {
        assertTrue(validador.validar("no.es.un.jwt").isEmpty());
    }

    @Test
    void subjectNoNumericoSeRechaza() {
        String token =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("no-numerico")
                                        .claim("rol", "DONANTE_HUMANO")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        assertTrue(validador.validar(token).isEmpty());
    }

    private String tokenFirmadoCon(
            String secretoDeFirma, java.util.function.Consumer<io.jsonwebtoken.JwtBuilder> claims) {
        SecretKey key = Keys.hmacShaKeyFor(secretoDeFirma.getBytes(StandardCharsets.UTF_8));
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder().signWith(key);
        claims.accept(builder);
        return builder.compact();
    }
}
