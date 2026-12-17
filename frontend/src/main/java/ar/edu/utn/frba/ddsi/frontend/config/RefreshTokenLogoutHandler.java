package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;

/**
 * Revoca el refresh token en el servicio de autenticación cuando el usuario cierra sesión.
 *
 * <p>Se registra desde el {@code .logout(...)} de la seguridad web: los handlers agregados se
 * ejecutan antes que el {@code SecurityContextLogoutHandler} que invalida la sesión, por lo que el
 * refresh token todavía se puede leer de la sesión.
 */
@Component
public class RefreshTokenLogoutHandler implements LogoutHandler {

    private static final Logger log = LoggerFactory.getLogger(RefreshTokenLogoutHandler.class);

    private final AuthRestClient authRestClient;

    public RefreshTokenLogoutHandler(AuthRestClient authRestClient) {
        this.authRestClient = authRestClient;
    }

    @Override
    public void logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return;
        }
        Object refreshToken = session.getAttribute(SessionConstants.REFRESH_TOKEN);
        if (refreshToken instanceof String token && !token.isBlank()) {
            authRestClient.logout(token);
        } else {
            log.debug("Sesión sin refresh token: nada que revocar en el logout");
        }
    }
}
