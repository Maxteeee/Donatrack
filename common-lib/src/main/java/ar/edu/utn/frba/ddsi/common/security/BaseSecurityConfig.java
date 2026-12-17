package ar.edu.utn.frba.ddsi.common.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Base de la configuración de seguridad para los servicios que validan JWT de forma stateless.
 *
 * <p>Cada servicio concreto extiende esta clase, la anota con {@code @Configuration} e implementa
 * {@link #configurarAutorizacion(HttpSecurity)} con su matriz de permisos. Acá queda todo lo común:
 * CSRF deshabilitado, sesión stateless, errores 401/403 en JSON y el filtro JWT.
 *
 * <p>Las beans que se registran acá: el validador, los handlers de error, el manager de token
 * interno y la property {@code app.jwt.secret}. Como ningún servicio escanea el paquete de
 * common-lib, todo se expone desde esta clase (que sí es superclassa de un {@code @Configuration}
 * escaneado).
 */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(JwtProperties.class)
public abstract class BaseSecurityConfig {

    @Bean
    public JwtTokenValidator jwtTokenValidator(JwtProperties jwtProperties) {
        return new JwtTokenValidator(jwtProperties);
    }

    @Bean
    public JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint(
            tools.jackson.databind.ObjectMapper objectMapper) {
        return new JwtAuthenticationEntryPoint(objectMapper);
    }

    @Bean
    public ForbiddenAccessDeniedHandler forbiddenAccessDeniedHandler(
            tools.jackson.databind.ObjectMapper objectMapper) {
        return new ForbiddenAccessDeniedHandler(objectMapper);
    }

    @Bean
    public InternalTokenOrAdminAuthorizationManager internalTokenOrAdminAuthorizationManager(
            @Value("${app.auth.internal-token:}") String internalToken) {
        return new InternalTokenOrAdminAuthorizationManager(internalToken);
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtTokenValidator jwtTokenValidator,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            ForbiddenAccessDeniedHandler forbiddenAccessDeniedHandler,
            InternalTokenOrAdminAuthorizationManager internalTokenOrAdmin)
            throws Exception {

        // Se construye acá y no como @Bean: un Filter expuesto como bean lo registra además el
        // contenedor servlet (y MockMvc en tests), y como es OncePerRequestFilter la segunda
        // invocación se saltearía dejando el request sin autenticar.
        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(jwtTokenValidator);

        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(
                        sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(HttpMethod.OPTIONS, "/**")
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.GET, "/actuator/health/liveness")
                                        .permitAll())
                .exceptionHandling(
                        errores ->
                                errores.authenticationEntryPoint(jwtAuthenticationEntryPoint)
                                        .accessDeniedHandler(forbiddenAccessDeniedHandler))
                .addFilterBefore(
                        jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        configurarAutorizacion(http, internalTokenOrAdmin);

        return http.build();
    }

    /**
     * Define las reglas de autorización del servicio. Debe llamar a {@code
     * http.authorizeHttpRequests(...)} una única vez y siempre arrancando con los endpoints
     * públicos (health, api-docs, callbacks) antes de {@code anyRequest().authenticated()}.
     *
     * @param internalTokenOrAdmin manager para los endpoints que aceptan el header interno {@code
     *     X-Internal-Token} o bien un JWT con rol {@code ADMINISTRADOR}
     */
    protected abstract void configurarAutorizacion(
            HttpSecurity http, InternalTokenOrAdminAuthorizationManager internalTokenOrAdmin)
            throws Exception;
}
