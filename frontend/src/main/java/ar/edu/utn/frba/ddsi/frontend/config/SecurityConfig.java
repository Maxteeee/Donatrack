package ar.edu.utn.frba.ddsi.frontend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private static final String ADMINISTRADOR = "ADMINISTRADOR";
    private static final String DONANTE_HUMANO = "DONANTE_HUMANO";
    private static final String REPRESENTANTE_DONANTE_JURIDICO = "REPRESENTANTE_DONANTE_JURIDICO";
    private static final String REPRESENTANTE_ENTIDAD_BENEFICIARIA =
            "REPRESENTANTE_ENTIDAD_BENEFICIARIA";
    private static final String CHOFER = "CHOFER";

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            RefreshTokenLogoutHandler refreshTokenLogoutHandler,
            AccesoDenegadoHandler accesoDenegadoHandler,
            SesionRequeridaEntryPoint sesionRequeridaEntryPoint)
            throws Exception {
        http.authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(HttpMethod.GET, "/actuator/health/liveness")
                                        .permitAll()
                                        .requestMatchers(
                                                "/",
                                                "/landing",
                                                "/error",
                                                "/info-legal",
                                                "/entregas-entregadas",
                                                "/imagenes/entregas/**",
                                                "/login",
                                                "/logout",
                                                "/registro/**",
                                                "/recuperar-contrasenia",
                                                "/resetear-contrasenia",
                                                "/css/**",
                                                "/js/**",
                                                "/images/**",
                                                "/webjars/**")
                                        .permitAll()
                                        .requestMatchers(RutasPorRol.ADMIN + "/**")
                                        .hasRole(ADMINISTRADOR)
                                        .requestMatchers(RutasPorRol.DONANTE + "/**")
                                        .hasAnyRole(DONANTE_HUMANO, REPRESENTANTE_DONANTE_JURIDICO)
                                        .requestMatchers(RutasPorRol.ENTIDAD + "/**")
                                        .hasRole(REPRESENTANTE_ENTIDAD_BENEFICIARIA)
                                        .requestMatchers(RutasPorRol.CHOFER + "/**")
                                        .hasRole(CHOFER)
                                        .anyRequest()
                                        .authenticated())
                .csrf(Customizer.withDefaults())
                .headers(
                        headers ->
                                headers.frameOptions(
                                        HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .exceptionHandling(
                        ex ->
                                ex.authenticationEntryPoint(sesionRequeridaEntryPoint)
                                        .accessDeniedHandler(accesoDenegadoHandler))
                .logout(
                        logout ->
                                logout.addLogoutHandler(refreshTokenLogoutHandler)
                                        .logoutUrl("/logout")
                                        .logoutSuccessUrl("/login")
                                        .permitAll());
        return http.build();
    }
}
