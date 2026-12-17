package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils;
import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils.RefreshTokenEmitido;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.UnauthorizedException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    static final String MENSAJE_CREDENCIALES = "El correo o la contraseña no son correctos";

    private final UsuariosRepository usuariosRepository;
    private final RefreshTokenService refreshTokenService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final String hashDeReferencia;

    public LoginService(
            UsuariosRepository usuariosRepository,
            RefreshTokenService refreshTokenService,
            PasswordEncoder passwordEncoder,
            JwtUtils jwtUtils) {
        this.usuariosRepository = usuariosRepository;
        this.refreshTokenService = refreshTokenService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.hashDeReferencia = passwordEncoder.encode(UUID.randomUUID().toString());
    }

    public Usuario autenticarUsuario(String email, String contrasena) {
        Usuario usuario = usuariosRepository.buscarPorEmail(email).orElse(null);

        if (usuario == null) {
            passwordEncoder.matches(contrasena, hashDeReferencia);
            throw new UnauthorizedException(MENSAJE_CREDENCIALES);
        }

        if (!passwordEncoder.matches(contrasena, usuario.getContrasenaHasheada())) {
            throw new UnauthorizedException(MENSAJE_CREDENCIALES);
        }

        if (!usuario.estaActivo()) {
            throw new UnauthorizedException(
                    "Tu cuenta todavía no fue activada. Contactá al administrador para activarla.");
        }

        return usuario;
    }

    public String generarAccessToken(Usuario usuario) {
        return jwtUtils.generarAccessToken(usuario);
    }

    public RefreshTokenEmitido generarRefreshToken(Usuario usuario) {
        return refreshTokenService.emitir(usuario);
    }
}
