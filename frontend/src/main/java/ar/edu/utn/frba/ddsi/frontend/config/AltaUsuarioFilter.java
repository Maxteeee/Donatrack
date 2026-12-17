package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Un único resultado por formulario procesado, incluso cuando el controller devuelve HTTP 200 por
 * error.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class AltaUsuarioFilter extends OncePerRequestFilter {
    private static final String RESULTADO = "donatrack.alta.resultado";
    private static final Map<String, String> TIPOS =
            Map.of(
                    "/registro/donante-humano", "donante_humano",
                    "/registro/donante-juridico", "donante_juridico",
                    "/registro/entidad-beneficiaria", "entidad_beneficiaria",
                    "/admin/ingresos/donante", "donante_humano",
                    "/admin/ingresos/donante/juridico", "donante_juridico");

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !"POST".equals(request.getMethod()) || !TIPOS.containsKey(request.getServletPath());
    }

    public static void registrarFallo(Throwable error) {
        var attributes = RequestContextHolder.getRequestAttributes();
        if (attributes != null)
            attributes.setAttribute(
                    RESULTADO,
                    ObservabilidadAlta.resultado(error),
                    RequestAttributes.SCOPE_REQUEST);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String ruta = request.getServletPath();
        String origen = ruta.startsWith("/admin/") ? "administrador" : "publico";
        try (var alta = ObservabilidadAlta.actual().iniciarRegistro(TIPOS.get(ruta), origen)) {
            try {
                chain.doFilter(request, response);
                Object resultado = request.getAttribute(RESULTADO);
                if ("error".equals(resultado) || response.getStatus() >= 500) alta.error();
                else if (resultado != null || response.getStatus() >= 400) alta.rechazar();
                else if (response.getStatus() >= 300 && response.getStatus() < 400) alta.exito();
                // Los formularios devueltos con HTTP 200 son rechazos de validación.
            } catch (ServletException | IOException | RuntimeException error) {
                alta.fallar(error);
                throw error;
            }
        }
    }
}
