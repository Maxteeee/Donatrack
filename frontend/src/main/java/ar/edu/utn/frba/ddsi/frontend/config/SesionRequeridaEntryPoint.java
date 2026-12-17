package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.models.enums.MotivoAcceso;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Redirige al login cuando el usuario todavía no inició sesión.
 *
 * <p>El motivo le permite al login distinguir "nunca inició sesión" de "la sesión se venció", y la
 * ruta original permite devolverlo a donde estaba una vez que se loguee.
 */
@Component
public class SesionRequeridaEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException {
        String url =
                request.getContextPath() + "/login?motivo=" + MotivoAcceso.SESION_REQUERIDA.name();
        if ("GET".equals(request.getMethod())) {
            String ruta = rutaOriginal(request);
            if (ruta != null) {
                url += "&redirect=" + URLEncoder.encode(ruta, StandardCharsets.UTF_8);
            }
        }
        response.sendRedirect(url);
    }

    private String rutaOriginal(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        String contexto = request.getContextPath();
        if (contexto != null && !contexto.isEmpty() && ruta.startsWith(contexto)) {
            ruta = ruta.substring(contexto.length());
        }
        return ruta.isBlank() ? null : ruta;
    }
}
