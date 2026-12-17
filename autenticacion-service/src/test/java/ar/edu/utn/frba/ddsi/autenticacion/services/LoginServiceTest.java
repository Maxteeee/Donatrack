package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils;
import ar.edu.utn.frba.ddsi.autenticacion.config.JwtProperties;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.UnauthorizedException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.RefreshTokensRepository;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class LoginServiceTest {

    private static final String CONTRASENA = "contrasena123";

    @Mock private UsuariosRepository usuariosRepository;
    @Mock private RefreshTokensRepository refreshTokensRepository;

    private PasswordEncoder passwordEncoder;
    private LoginService loginService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        JwtUtils jwtUtils =
                new JwtUtils(
                        new JwtProperties("autenticacion-service-test-secret-cambiar-en", 60, 30));

        loginService =
                new LoginService(
                        usuariosRepository,
                        new RefreshTokenService(
                                refreshTokensRepository, usuariosRepository, jwtUtils),
                        passwordEncoder,
                        jwtUtils);
    }

    private Usuario usuarioConEstado(EstadoUsuario estado) {
        Usuario usuario =
                new Usuario(
                        "juan@donatrack.com",
                        passwordEncoder.encode(CONTRASENA),
                        RolUsuario.DONANTE_HUMANO,
                        estado);
        usuario.setId(7L);
        return usuario;
    }

    @Test
    void autenticaUnUsuarioActivo() {
        Usuario usuario = usuarioConEstado(EstadoUsuario.ACTIVO);
        when(usuariosRepository.buscarPorEmail("juan@donatrack.com"))
                .thenReturn(Optional.of(usuario));

        assertEquals(usuario, loginService.autenticarUsuario("juan@donatrack.com", CONTRASENA));
    }

    @Test
    void elBusquedaDeEmailIgnoraMayusculas() {
        Usuario usuario = usuarioConEstado(EstadoUsuario.ACTIVO);
        when(usuariosRepository.buscarPorEmail("JUAN@DONATRACK.COM"))
                .thenReturn(Optional.of(usuario));

        assertEquals(usuario, loginService.autenticarUsuario("JUAN@DONATRACK.COM", CONTRASENA));
    }

    @Test
    void rechazaUnEmailInexistente() {
        when(usuariosRepository.buscarPorEmail(any())).thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.autenticarUsuario("nadie@donatrack.com", CONTRASENA));
    }

    @Test
    void rechazaUnaContrasenaIncorrecta() {
        when(usuariosRepository.buscarPorEmail(any()))
                .thenReturn(Optional.of(usuarioConEstado(EstadoUsuario.ACTIVO)));

        assertThrows(
                UnauthorizedException.class,
                () -> loginService.autenticarUsuario("juan@donatrack.com", "malaclave"));
    }

    @Test
    void rechazaUnUsuarioPendienteDeConfirmacion() {
        when(usuariosRepository.buscarPorEmail(any()))
                .thenReturn(Optional.of(usuarioConEstado(EstadoUsuario.PENDIENTE)));

        UnauthorizedException ex =
                assertThrows(
                        UnauthorizedException.class,
                        () -> loginService.autenticarUsuario("juan@donatrack.com", CONTRASENA));

        assertEquals(
                "Tu cuenta todavía no fue activada. Contactá al administrador para activarla.",
                ex.getMessage());
    }

    @Test
    void generarAccessTokenDevuelveUnTokenDelUsuario() {
        Usuario usuario = usuarioConEstado(EstadoUsuario.ACTIVO);

        String token = loginService.generarAccessToken(usuario);

        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3);
    }
}
