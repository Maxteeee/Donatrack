package ar.edu.utn.frba.ddsi.notificaciones.config;

import ar.edu.utn.frba.ddsi.common.security.BaseSecurityConfig;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * Seguridad de notificaciones-service.
 *
 * <p>Públicos: documentación OpenAPI. El envío de notificaciones y la alta de contactos los usan
 * otros servicios (header {@code X-Internal-Token}) o un administrador. El resto requiere un JWT de
 * usuario autenticado.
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
                                .requestMatchers(
                                        HttpMethod.POST,
                                        "/notificaciones",
                                        "/contactos",
                                        "/contactos/lote")
                                .access(internalTokenOrAdmin)
                                .anyRequest()
                                .authenticated());
    }
}
