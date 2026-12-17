package ar.edu.utn.frba.ddsi.logisticaservice.config;

import ar.edu.utn.frba.ddsi.common.security.BaseSecurityConfig;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * Seguridad de logistica-service.
 *
 * <p>Públicos: documentación OpenAPI, el callback de routing (externo, que valida su firma {@code
 * X-Signature} dentro del controller) y las entregas ya confirmadas ({@code GET
 * /entregas/entregadas}), que consume la landing anónima. La simulación de ubicaciones y la
 * planificación de rutas del día siguiente son exclusivas de {@code ADMINISTRADOR}. Todo el resto
 * (consulta de camiones, rutas, el resto de las operaciones sobre entregas y el stream SSE)
 * requiere un JWT; el stream SSE lo recibe por query param {@code ?token=} porque EventSource no
 * puede mandar headers.
 */
@Configuration
public class SecurityConfig extends BaseSecurityConfig {

    @Override
    protected void configurarAutorizacion(
            HttpSecurity http, InternalTokenOrAdminAuthorizationManager internalTokenOrAdmin)
            throws Exception {
        http.authorizeHttpRequests(
                auth ->
                        auth.requestMatchers(
                                        "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html")
                                .permitAll()
                                .requestMatchers(HttpMethod.POST, "/routing/callback")
                                .permitAll()
                                .requestMatchers(HttpMethod.GET, "/entregas/entregadas")
                                .permitAll()
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/camiones/{id}/ubicacion/simular/**",
                                        "/rutas/planificar-dia-siguiente")
                                .hasRole("ADMINISTRADOR")
                                .requestMatchers("/camiones/chofer/**")
                                .hasRole("CHOFER")
                                .anyRequest()
                                .authenticated());
    }
}
