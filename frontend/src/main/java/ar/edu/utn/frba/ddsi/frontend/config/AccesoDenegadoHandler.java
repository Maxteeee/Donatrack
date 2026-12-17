package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.SecureRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;

/**
 * Convierte el 403 de Spring Security en la página de acceso denegado.
 *
 * <p>La página no muestra ni el rol real ni la ruta pedida: esos datos quedan en el log junto a un
 * código de referencia, que es lo único que ve el usuario para que soporte pueda correlacionar.
 */
@Component
public class AccesoDenegadoHandler implements AccessDeniedHandler {

    private static final Logger log = LoggerFactory.getLogger(AccesoDenegadoHandler.class);
    private static final String PREFIJO_REFERENCIA = "ACC-";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException {
        if (accessDeniedException instanceof CsrfException) {
            // Un token CSRF inválido no es un problema de permisos: la página de acceso denegado
            // mentiría. Se conserva el 403 pelado que ya devolvía Spring Security.
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String referencia = generarReferencia();
        log.warn(
                "Acceso denegado [{}] usuarioId={} ruta={}",
                referencia,
                usuarioActual(),
                request.getRequestURI());
        response.sendRedirect(request.getContextPath() + "/acceso-denegado?ref=" + referencia);
    }

    private String generarReferencia() {
        return PREFIJO_REFERENCIA + String.format("%06X", ALEATORIO.nextInt(0x1000000));
    }

    private String usuarioActual() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof UsuarioDTO usuario) {
            return String.valueOf(usuario.id());
        }
        return "desconocido";
    }
}
