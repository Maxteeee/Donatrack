package ar.edu.utn.frba.ddsi.autenticacion.controllers;

import ar.edu.utn.frba.ddsi.autenticacion.Utils.JwtUtils.RefreshTokenEmitido;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Auth.*;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.services.LoginService;
import ar.edu.utn.frba.ddsi.autenticacion.services.RecuperacionPasswordService;
import ar.edu.utn.frba.ddsi.autenticacion.services.RefreshTokenService;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@Tag(
        name = "Autenticacion",
        description = "Endpoints de login, refresh, logout, registro y consulta del usuario actual")
@RequestMapping("/auth")
public class AuthController {

    private final LoginService loginService;
    private final RefreshTokenService refreshTokenService;
    private final RecuperacionPasswordService recuperacionPasswordService;
    private final UsuarioService usuarioService;

    public AuthController(
            LoginService loginService,
            RefreshTokenService refreshTokenService,
            RecuperacionPasswordService recuperacionPasswordService,
            UsuarioService usuarioService) {
        this.loginService = loginService;
        this.refreshTokenService = refreshTokenService;
        this.recuperacionPasswordService = recuperacionPasswordService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    public TokenResponseDTO login(@RequestBody @Valid LoginRequestDTO request) {
        Usuario usuario = loginService.autenticarUsuario(request.email(), request.contrasena());

        String accessToken = loginService.generarAccessToken(usuario);
        RefreshTokenEmitido refreshToken = loginService.generarRefreshToken(usuario);
        LogNegocio.info(log, "Sesión iniciada: usuarioId={}", usuario.getId());

        return new TokenResponseDTO(accessToken, refreshToken.token());
    }

    @PostMapping("/refresh")
    public TokenResponseDTO refresh(@RequestBody @Valid RefreshRequestDTO request) {
        Usuario usuario = refreshTokenService.validarYRevocar(request.refreshToken());

        String accessToken = loginService.generarAccessToken(usuario);
        RefreshTokenEmitido refreshToken = loginService.generarRefreshToken(usuario);

        return new TokenResponseDTO(accessToken, refreshToken.token());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestBody @Valid RefreshRequestDTO request) {
        refreshTokenService.revocar(request.refreshToken());
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public RegistroResponseDTO registro(@RequestBody @Valid RegistroRequestDTO request) {
        return usuarioService.registrar(request.email(), request.contrasena(), request.rol());
    }

    @PostMapping("/recuperar-password")
    public RecuperarPasswordResponseDTO recuperarPassword(
            @RequestBody @Valid RecuperarPasswordRequestDTO request) {
        return recuperacionPasswordService.generarToken(request.email());
    }

    @PatchMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarPassword(
            @AuthenticationPrincipal Usuario usuario,
            @RequestBody @Valid CambiarPasswordRequestDTO request) {
        usuarioService.cambiarContrasena(
                usuario.getId(), request.contrasenaActual(), request.contrasenaNueva());
    }

    @GetMapping("/user")
    public UsuarioResponseDTO user(@AuthenticationPrincipal Usuario usuario) {
        return usuarioService.toResponse(usuarioService.buscar(usuario.getId()));
    }
}
