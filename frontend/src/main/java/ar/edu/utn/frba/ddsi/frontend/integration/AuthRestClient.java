package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.frontend.config.RefreshTokenInterceptor;
import ar.edu.utn.frba.ddsi.frontend.config.SessionConstants;
import ar.edu.utn.frba.ddsi.frontend.config.TokenPropagationInterceptor;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CambiarContraseniaRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.ErrorResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.LoginFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.LoginRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RecuperarContraseniaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RefreshRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RefreshResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroTemporalRequestDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroTemporalResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.TokenResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Cliente de integración contra el servicio de autenticación.
 *
 * <p>Toda falla de integración se informa como {@link AuthIntegrationException} con un mensaje apto
 * para el usuario, de modo que los controllers puedan mostrarlo en el formulario en lugar de
 * silenciar el error.
 */
@Component
public class AuthRestClient {

    private static final Logger log = LoggerFactory.getLogger(AuthRestClient.class);
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final String HEADER_TOKEN_INTERNO = "X-Internal-Token";

    private final RestClient authRestClient;
    private final RestClient sesionRestClient;
    private final String internalToken;

    public AuthRestClient(
            @Qualifier("authBackendRestClient") RestClient authRestClient,
            @Value("${app.auth.internal-token:}") String internalToken) {
        this.authRestClient = authRestClient;
        // Para operaciones del usuario logueado: manda su token y lo renueva si venció.
        this.sesionRestClient =
                authRestClient
                        .mutate()
                        .requestInterceptor(new TokenPropagationInterceptor())
                        .requestInterceptor(new RefreshTokenInterceptor(authRestClient))
                        .build();
        this.internalToken = internalToken;
    }

    public AuthResponseDTO iniciarSesion(LoginFormDTO form) {
        TokenResponseDTO tokens;
        try {
            tokens =
                    authRestClient
                            .post()
                            .uri("/auth/login")
                            .body(new LoginRequestDTO(form.getEmail(), form.getContrasenia()))
                            .retrieve()
                            .body(TokenResponseDTO.class);
        } catch (RestClientException e) {
            throw new AuthIntegrationException(
                    mensajeParaElUsuario(e, "No se pudo iniciar sesión"), e);
        }

        if (tokens == null || tokens.accessToken() == null || tokens.accessToken().isBlank()) {
            throw new AuthIntegrationException(
                    "No pudimos iniciar sesión. Probá nuevamente en unos minutos.");
        }

        UsuarioResponseDTO usuario = obtenerUsuarioDeAuth(tokens.accessToken());
        if (usuario.rol() == null) {
            throw new AuthIntegrationException(
                    "Tu usuario no tiene un rol asignado. Consultá con el administrador.");
        }

        return new AuthResponseDTO(
                tokens.accessToken(), tokens.refreshToken(), null, toUsuarioDTO(usuario));
    }

    public void logout(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        try {
            authRestClient
                    .post()
                    .uri("/auth/logout")
                    .body(new RefreshRequestDTO(refreshToken))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("No se pudo notificar el logout al servicio de autenticación", e);
        }
    }

    /**
     * Pide al servicio de autenticación el enlace para recuperar la contraseña.
     *
     * @throws AuthIntegrationException si el servicio de autenticación rechazó la operación o no se
     *     pudo contactar con él
     */
    public void iniciarRecuperacion(RecuperarContraseniaFormDTO form) {
        try {
            authRestClient
                    .post()
                    .uri("/auth/recuperar-password")
                    .body(form)
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Solicitud de recuperación de contraseña aceptada por autenticación");
        } catch (RestClientException e) {
            throw new AuthIntegrationException(
                    mensajeParaElUsuario(e, "No se pudo iniciar la recuperación de contraseña"), e);
        }
    }

    /**
     * Cambia la contraseña del usuario que inició sesión.
     *
     * @throws AuthIntegrationException si la contraseña actual no coincide, la nueva no es válida o
     *     no se pudo contactar con el servicio de autenticación
     */
    public void cambiarContrasenia(String actual, String nueva) {
        try {
            sesionRestClient
                    .patch()
                    .uri("/auth/password")
                    .body(new CambiarContraseniaRequestDTO(actual, nueva))
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Contraseña cambiada por el usuario");
        } catch (RestClientException e) {
            throw new AuthIntegrationException(
                    mensajeParaElUsuario(e, "No se pudo cambiar la contraseña"), e);
        }
    }

    public RefreshResponseDTO refresh(String refreshToken) {
        try {
            return authRestClient
                    .post()
                    .uri("/auth/refresh")
                    .body(new RefreshRequestDTO(refreshToken))
                    .retrieve()
                    .body(RefreshResponseDTO.class);
        } catch (RestClientException e) {
            log.warn("No se pudo refrescar el token de acceso", e);
            return null;
        }
    }

    /**
     * Crea la cuenta en el servicio de autenticación. El usuario queda en estado PENDIENTE hasta
     * que el servicio de donaciones confirme el alta del perfil y lo active.
     *
     * @return el id de la cuenta creada, que el registro usa para vincular el perfil y activarla
     * @throws AuthIntegrationException si el servicio de autenticación rechazó la operación o no se
     *     pudo contactar con él
     */
    public Long registrar(String email, String contrasena, RolUsuario rol) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "crear_cuenta",
                        rol.name().toLowerCase(java.util.Locale.ROOT),
                        () -> {
                            try {
                                RegistroResponseDTO respuesta =
                                        authRestClient
                                                .post()
                                                .uri("/auth/registro")
                                                .body(
                                                        new RegistroRequestDTO(
                                                                email, contrasena, rol))
                                                .retrieve()
                                                .body(RegistroResponseDTO.class);
                                if (respuesta == null || respuesta.usuarioAuthId() == null) {
                                    throw new AuthIntegrationException(
                                            "El servicio de autenticación no confirmó la creación de la cuenta");
                                }
                                log.debug(
                                        "Alta de cuenta confirmada por autenticación: usuarioAuthId={}",
                                        respuesta.usuarioAuthId());
                                return respuesta.usuarioAuthId();
                            } catch (RestClientException e) {
                                throw new AuthIntegrationException(
                                        mensajeParaElUsuario(e, "No se pudo crear la cuenta"), e);
                            }
                        });
    }

    /**
     * Crea la cuenta de un registro que inicia un administrador, con una contraseña generada por el
     * servicio de autenticación en lugar de elegida por el donante. La respuesta la devuelve en
     * claro para poder comunicársela al titular.
     *
     * <p>El usuario queda en estado PENDIENTE hasta que el servicio de donaciones confirme el alta
     * del perfil y lo active, igual que en el registro público.
     *
     * @return el id de la cuenta creada y la contraseña temporal para mostrarla al administrador
     * @throws AuthIntegrationException si el servicio de autenticación rechazó la operación o no se
     *     pudo contactar con él
     */
    public RegistroTemporalResponseDTO registrarConContrasenaTemporal(
            String email, RolUsuario rol) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "crear_cuenta",
                        rol.name().toLowerCase(java.util.Locale.ROOT),
                        () -> {
                            try {
                                RegistroTemporalResponseDTO respuesta =
                                        authRestClient
                                                .post()
                                                .uri("/auth/users")
                                                .header(HEADER_TOKEN_INTERNO, internalToken)
                                                .body(new RegistroTemporalRequestDTO(email, rol))
                                                .retrieve()
                                                .body(RegistroTemporalResponseDTO.class);
                                if (respuesta == null
                                        || respuesta.usuarioAuthId() == null
                                        || respuesta.contrasenaTemporal() == null) {
                                    throw new AuthIntegrationException(
                                            "El servicio de autenticación no confirmó la creación de la cuenta");
                                }
                                // Solo el id se loguea: la contraseña temporal nunca se registra.
                                log.debug(
                                        "Alta de cuenta confirmada por autenticación: usuarioAuthId={}",
                                        respuesta.usuarioAuthId());
                                return respuesta;
                            } catch (RestClientException e) {
                                throw new AuthIntegrationException(
                                        mensajeParaElUsuario(e, "No se pudo crear la cuenta"), e);
                            }
                        });
    }

    /**
     * Da de baja en autenticación una cuenta recién creada que no llegó a tener perfil (donaciones
     * rechazó el alta). Es best-effort: si la baja falla, la cuenta queda PENDIENTE y el scheduler
     * de autenticación la elimina; nunca se propaga el error para no tapar la falla original.
     */
    public void darDeBaja(Long usuarioAuthId) {
        if (usuarioAuthId == null) {
            return;
        }
        try (var etapa = ObservabilidadAlta.actual().iniciarEtapa("compensar_cuenta", "cuenta")) {
            try {
                authRestClient
                        .delete()
                        .uri("/auth/users/{id}", usuarioAuthId)
                        .header(HEADER_TOKEN_INTERNO, internalToken)
                        .retrieve()
                        .toBodilessEntity();
                log.debug("Cuenta {} dada de baja en el servicio de autenticación", usuarioAuthId);
            } catch (HttpClientErrorException.NotFound e) {
                // Donaciones ya la dio de baja al revertir el alta: el estado buscado ya está.
                log.debug(
                        "La cuenta {} ya no existe en el servicio de autenticación", usuarioAuthId);
            } catch (RestClientException e) {
                etapa.fallar(e);
                log.warn(
                        "No se pudo dar de baja la cuenta {} en el servicio de autenticación",
                        usuarioAuthId,
                        e);
            }
        }
    }

    public UsuarioDTO obtenerUsuarioActual() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes requestAttributes)) {
            return null;
        }
        HttpServletRequest request = requestAttributes.getRequest();
        HttpSession session = request.getSession(false);
        if (session == null) {
            return null;
        }
        Object usuario = session.getAttribute(SessionConstants.USUARIO);
        return usuario instanceof UsuarioDTO usuarioDTO ? usuarioDTO : null;
    }

    private UsuarioResponseDTO obtenerUsuarioDeAuth(String accessToken) {
        try {
            UsuarioResponseDTO usuario =
                    authRestClient
                            .get()
                            .uri("/auth/user")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                            .retrieve()
                            .body(UsuarioResponseDTO.class);
            if (usuario == null) {
                throw new AuthIntegrationException(
                        "El servicio de autenticación no devolvió los datos del usuario");
            }
            return usuario;
        } catch (RestClientException e) {
            throw new AuthIntegrationException(
                    mensajeParaElUsuario(e, "No se pudo obtener el usuario autenticado"), e);
        }
    }

    private UsuarioDTO toUsuarioDTO(UsuarioResponseDTO usuario) {
        return new UsuarioDTO(usuario.id(), null, null, usuario.email(), usuario.rol(), null);
    }

    private String mensajeParaElUsuario(RestClientException e, String mensajePorDefecto) {
        if (e instanceof HttpClientErrorException clienteError) {
            String mensaje = mensajeDeError(clienteError);
            return mensaje;
        }
        if (e instanceof ResourceAccessException) {
            return "No pudimos comunicarnos con el sistema. " + "Probá nuevamente en unos minutos.";
        }
        if (e instanceof RestClientResponseException) {
            return "El sistema devolvió un error inesperado. Probá nuevamente en unos minutos.";
        }
        return mensajePorDefecto;
    }

    private String mensajeDeError(HttpClientErrorException e) {
        try {
            ErrorResponseDTO error =
                    OBJECT_MAPPER.readValue(e.getResponseBodyAsString(), ErrorResponseDTO.class);
            if (error != null && error.message() != null && !error.message().isBlank()) {
                return error.message();
            }
        } catch (JacksonException eDeParseo) {
            log.debug("No se pudo interpretar la respuesta de error de autenticación", eDeParseo);
        }
        return "No pudimos procesar la solicitud. Revisá los datos ingresados e intentá de nuevo.";
    }
}
