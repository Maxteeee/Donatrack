package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils;
import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils.RefreshTokenEmitido;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.autenticacion.exceptions.domain.api.UnauthorizedException;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.RefreshToken;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.RefreshTokensRepository;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import io.jsonwebtoken.Claims;
import java.time.Instant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RefreshTokenService {

    private final RefreshTokensRepository refreshTokensRepository;
    private final UsuariosRepository usuariosRepository;
    private final JwtUtils jwtUtils;

    public RefreshTokenService(
            RefreshTokensRepository refreshTokensRepository,
            UsuariosRepository usuariosRepository,
            JwtUtils jwtUtils) {
        this.refreshTokensRepository = refreshTokensRepository;
        this.usuariosRepository = usuariosRepository;
        this.jwtUtils = jwtUtils;
    }

    public RefreshTokenEmitido emitir(Usuario usuario) {
        RefreshTokenEmitido emitido = jwtUtils.generarRefreshToken(usuario);

        refreshTokensRepository.guardar(
                new RefreshToken(
                        emitido.jti(), usuario.getId(), emitido.expiraEn(), Instant.now()));

        return emitido;
    }

    public void revocar(String refreshToken) {
        refreshTokensRepository
                .buscarPorJti(jtiDe(refreshToken))
                .ifPresent(
                        token -> {
                            boolean yaRevocado = token.revocado();
                            token.revocar();
                            refreshTokensRepository.guardar(token);
                            if (!yaRevocado)
                                LogNegocio.info(
                                        log, "Sesión cerrada: usuarioId={}", token.getUsuarioId());
                        });
    }

    public Usuario validarYRevocar(String refreshToken) {
        Claims claims = jwtUtils.parsearClaims(refreshToken);

        if (!jwtUtils.esDeTipoRefresh(claims)) {
            throw new UnauthorizedException("El token no es un refresh token");
        }

        RefreshToken almacenado =
                refreshTokensRepository
                        .buscarPorJti(jtiDe(refreshToken))
                        .orElseThrow(
                                () -> new UnauthorizedException("El refresh token no es valido"));

        if (almacenado.revocado()) {
            throw new UnauthorizedException("El refresh token fue revocado");
        }

        if (almacenado.vencido(Instant.now())) {
            throw new UnauthorizedException("El refresh token esta vencido");
        }

        almacenado.revocar();
        refreshTokensRepository.guardar(almacenado);

        return usuariosRepository
                .buscarPorId(jwtUtils.subjectId(claims))
                .orElseThrow(() -> new NotFoundException("No se encontro un usuario con ese id"));
    }

    private String jtiDe(String refreshToken) {
        String jti = jwtUtils.parsearClaims(refreshToken).getId();

        if (jti == null) {
            throw new UnauthorizedException("El refresh token no es valido");
        }

        return jti;
    }
}
