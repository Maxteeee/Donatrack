package ar.edu.utn.frba.ddsi.autenticacion.Utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.edu.utn.frba.ddsi.autenticacion.config.JwtProperties;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JwtUtilsTest {

    private static final String SECRET = "autenticacion-service-test-secret-cambiar-en-produccion";

    private JwtUtils jwtUtils;
    private Usuario usuario;

    @BeforeEach
    void setUp() {
        jwtUtils = new JwtUtils(new JwtProperties(SECRET, 60, 30));

        usuario =
                new Usuario(
                        "juan@donatrack.com",
                        "hash",
                        RolUsuario.DONANTE_HUMANO,
                        EstadoUsuario.ACTIVO);
        usuario.setId(42L);
        usuario.agregarPermiso(Permiso.GESTIONAR_DONACIONES);
    }

    @Test
    void elAccessTokenLlevaSubjectIssuerRolYPermisos() {
        Claims claims = jwtUtils.parsearClaims(jwtUtils.generarAccessToken(usuario));

        assertEquals("42", claims.getSubject());
        assertEquals("autenticacion-service", claims.getIssuer());
        assertEquals("DONANTE_HUMANO", claims.get(JwtUtils.CLAIM_ROL, String.class));
        assertEquals(
                List.of("GESTIONAR_DONACIONES"), claims.get(JwtUtils.CLAIM_PERMISOS, List.class));
        assertNotEquals(0, claims.getIssuedAt().getTime());
        assertTrue(claims.getExpiration().after(claims.getIssuedAt()));
    }

    @Test
    void elAccessTokenNoEsDeTipoRefresh() {
        Claims claims = jwtUtils.parsearClaims(jwtUtils.generarAccessToken(usuario));

        assertFalse(jwtUtils.esDeTipoRefresh(claims));
    }

    @Test
    void elRefreshTokenNoExpiraEnElMomento() {
        Claims claims = jwtUtils.parsearClaims(jwtUtils.generarRefreshToken(usuario).token());

        assertTrue(jwtUtils.esDeTipoRefresh(claims));
    }

    @Test
    void cadaRefreshTokenTieneUnJtiDistinto() {
        String primero = jwtUtils.generarRefreshToken(usuario).jti();
        String segundo = jwtUtils.generarRefreshToken(usuario).jti();

        assertNotEquals(primero, segundo);
    }

    @Test
    void elAccessTokenExpiraEnSesentaMinutos() {
        Instant ahora = Instant.now();
        Claims claims = jwtUtils.parsearClaims(jwtUtils.generarAccessToken(usuario));

        long minutos =
                claims.getExpiration().toInstant().toEpochMilli() / 60000
                        - claims.getIssuedAt().toInstant().toEpochMilli() / 60000;

        assertEquals(60, minutos);
        assertTrue(claims.getExpiration().toInstant().isAfter(ahora));
    }

    @Test
    void elAccessTokenNoTieneClaimDeTipo() {
        Claims claims = jwtUtils.parsearClaims(jwtUtils.generarAccessToken(usuario));

        assertNull(claims.get(JwtUtils.CLAIM_TYPE));
    }

    @Test
    void validaUnTokenFirmado() {
        assertTrue(jwtUtils.validarToken(jwtUtils.generarAccessToken(usuario)));
    }

    @Test
    void rechazaUnTokenAdulterado() {
        String token = jwtUtils.generarAccessToken(usuario);
        String adulterado = token.substring(0, token.length() - 2) + "xx";

        assertFalse(jwtUtils.validarToken(adulterado));
    }

    @Test
    void rechazaUnTokenDeOtroSecret() {
        JwtUtils otro =
                new JwtUtils(new JwtProperties("otro-secret-suficientemente-largo-123456", 60, 30));

        assertFalse(otro.validarToken(jwtUtils.generarAccessToken(usuario)));
    }

    @Test
    void rechazaUnTokenInvalido() {
        assertFalse(jwtUtils.validarToken("no-es-un-jwt"));
    }
}
