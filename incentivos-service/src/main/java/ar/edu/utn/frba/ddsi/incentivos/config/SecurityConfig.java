package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.common.security.BaseSecurityConfig;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * Seguridad de incentivos-service.
 *
 * <p>Públicos: health y documentación OpenAPI. La creación de perfiles y el registro/confirmación
 * de donaciones los llama donaciones-service (header {@code X-Internal-Token}) o un administrador.
 * Las mutaciones del catálogo (insignias, misiones, categorías) y la persistencia del ranking son
 * exclusivas de {@code ADMINISTRADOR}. El resto (consulta de perfiles, misiones, métricas y
 * ranking) requiere un JWT de usuario autenticado.
 */
@Configuration
public class SecurityConfig extends BaseSecurityConfig {

    @Override
    protected void configurarAutorizacion(
            HttpSecurity http, InternalTokenOrAdminAuthorizationManager internalTokenOrAdmin)
            throws Exception {
        http.authorizeHttpRequests(
                auth -> {
                    // Mutaciones del catálogo y persistencia del ranking: solo ADMINISTRADOR.
                    for (HttpMethod metodo :
                            List.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.DELETE)) {
                        auth.requestMatchers(
                                        metodo,
                                        "/api/insignias",
                                        "/api/insignias/**",
                                        "/api/misiones",
                                        "/api/misiones/**",
                                        "/api/categorias",
                                        "/api/categorias/**",
                                        "/api/ranking/persistir")
                                .hasRole("ADMINISTRADOR");
                    }

                    auth.requestMatchers(
                                    "/health",
                                    "/v3/api-docs/**",
                                    "/swagger-ui/**",
                                    "/swagger-ui.html")
                            .permitAll()
                            .requestMatchers(
                                    HttpMethod.POST,
                                    "/incentivos/perfil",
                                    "/perfiles/lote",
                                    "/incentivos/{id}/donacion/registrar",
                                    "/incentivos/{id}/donacion/confirmar")
                            .access(internalTokenOrAdmin)
                            .anyRequest()
                            .authenticated();
                });
    }
}
