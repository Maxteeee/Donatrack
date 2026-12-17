package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.common.security.BaseSecurityConfig;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.security.authorization.AuthorityAuthorizationManager;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManagers;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Seguridad de donaciones-service.
 *
 * <p>Públicos: health, documentación OpenAPI, las estadísticas generales, el detalle de una entidad
 * beneficiaria y las donaciones recientes, que consume la landing anónima. Del resto de los
 * endpoints de entidades (listado y subrecursos) y de donaciones sigue haciendo falta un JWT. Las
 * altas de donantes y entidades beneficiarias se consumen desde el panel de administración (JWT de
 * {@code ADMINISTRADOR}) o desde el frontend durante el registro público (header {@code
 * X-Internal-Token}), que primero crea la cuenta en autenticación y luego pide el alta del perfil.
 * Las donaciones segmentadas se consultan y actualizan desde logística-service (header {@code
 * X-Internal-Token}) o un administrador, y la notificación de logística entra por el mismo camino.
 * La configuración de asignación es exclusiva de {@code ADMINISTRADOR}. El catálogo de categorias y
 * subcategorías se administra solo desde el panel: crearlas o editarlas es exclusivo de {@code
 * ADMINISTRADOR}, porque de él dependen los tipos de bien y las unidades con las que se declara una
 * donación. Consultar el catálogo sí requiere cualquier usuario autenticado, ya que lo consumen los
 * selects de registro de donaciones, las necesidades de las entidades beneficiarias y los filtros
 * del panel. El resto (donantes, necesidades, etc.) requiere un JWT de usuario autenticado. Las
 * propuestas de asignación ({@code POST} y {@code GET /propuestas}) son exclusivas de {@code
 * ADMINISTRADOR}.
 */
@Configuration
public class SecurityConfig extends BaseSecurityConfig {
    private final String rutaGraphQl;

    public SecurityConfig(@Value("${spring.graphql.http.path:/graphql}") String rutaGraphQl) {
        this.rutaGraphQl = rutaGraphQl;
    }

    @Override
    protected void configurarAutorizacion(
            HttpSecurity http, InternalTokenOrAdminAuthorizationManager internalTokenOrAdmin)
            throws Exception {
        http.authorizeHttpRequests(
                auth ->
                        auth.requestMatchers(
                                        "/health",
                                        "/v3/api-docs/**",
                                        "/swagger-ui/**",
                                        "/swagger-ui.html")
                                .permitAll()
                                .requestMatchers(HttpMethod.GET, "/estadisticas")
                                .permitAll()
                                .requestMatchers(HttpMethod.GET, "/entidades-beneficiarias/*")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/donaciones/recientes",
                                        "/donaciones/destacadas")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/donantes/humanos",
                                        "/donantes/juridicos",
                                        "/entidades-beneficiarias")
                                .access(internalTokenOrAdmin)
                                .requestMatchers(
                                        HttpMethod.GET, "/importaciones", "/importaciones/**")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.POST, "/donantes/importar-csv")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(
                                        HttpMethod.GET,
                                        "/donaciones-segmentadas",
                                        "/donaciones-segmentadas/**")
                                .access(internalTokenOrAdmin)
                                .requestMatchers(
                                        HttpMethod.PATCH, "/donaciones-segmentadas/*/destacada")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.PATCH, "/donaciones-segmentadas/**")
                                .access(internalTokenOrAdmin)
                                .requestMatchers(
                                        HttpMethod.POST, "/donaciones-segmentadas/detalles-mapa")
                                .access(internalTokenOrAdmin)
                                .requestMatchers(HttpMethod.POST, "/notificaciones-logistica")
                                .access(internalTokenOrAdmin)
                                .requestMatchers(
                                        "/admin/asignacion-config", "/admin/asignacion-config/**")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.POST, "/categorias", "/subcategorias")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(
                                        HttpMethod.PUT, "/categorias/*", "/subcategorias/*")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.POST, "/propuestas")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.GET, "/propuestas")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers(HttpMethod.POST, rutaGraphQl)
                                .access(
                                        AuthorizationManagers.allOf(
                                                AuthorityAuthorizationManager.hasRole(
                                                        "ADMINISTRADOR"),
                                                (autenticacion, contexto) -> {
                                                    String header =
                                                            contexto.getRequest()
                                                                    .getHeader(
                                                                            HttpHeaders
                                                                                    .AUTHORIZATION);
                                                    return new AuthorizationDecision(
                                                            header != null
                                                                    && header.startsWith(
                                                                            "Bearer "));
                                                }))
                                .anyRequest()
                                .authenticated());

        var postGraphQl =
                PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, rutaGraphQl);
        var contextoSolicitud = new RequestAttributeSecurityContextRepository();
        // Se guarda después de autorizar el POST para que ASYNC recupere la identidad ya validada.
        http.addFilterAfter(
                new OncePerRequestFilter() {
                    @Override
                    protected boolean shouldNotFilter(HttpServletRequest request) {
                        return !postGraphQl.matches(request);
                    }

                    @Override
                    protected void doFilterInternal(
                            HttpServletRequest request,
                            HttpServletResponse response,
                            FilterChain chain)
                            throws ServletException, IOException {
                        contextoSolicitud.saveContext(
                                SecurityContextHolder.getContext(), request, response);
                        chain.doFilter(request, response);
                    }
                },
                AuthorizationFilter.class);
    }
}
