package ar.edu.utn.frba.ddsi.autenticacion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            InternalOrAdminAuthorizationManager internalOrAdminAuthorizationManager,
            UnauthorizedEntryPoint unauthorizedEntryPoint,
            ForbiddenAccessDeniedHandler forbiddenAccessDeniedHandler)
            throws Exception {

        http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(
                        sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(
                        auth ->
                                auth.requestMatchers(HttpMethod.GET, "/actuator/health/liveness")
                                        .permitAll()
                                        .requestMatchers("/health")
                                        .permitAll()
                                        .requestMatchers(
                                                HttpMethod.POST,
                                                "/auth/login",
                                                "/auth/refresh",
                                                "/auth/registro",
                                                "/auth/logout",
                                                "/auth/recuperar-password")
                                        .permitAll()
                                        .requestMatchers(HttpMethod.GET, "/auth/user")
                                        .authenticated()
                                        .requestMatchers(HttpMethod.PATCH, "/auth/password")
                                        .authenticated()
                                        .requestMatchers("/auth/users/**")
                                        .access(internalOrAdminAuthorizationManager)
                                        .anyRequest()
                                        .denyAll())
                .exceptionHandling(
                        errores ->
                                errores.authenticationEntryPoint(unauthorizedEntryPoint)
                                        .accessDeniedHandler(forbiddenAccessDeniedHandler))
                .addFilterBefore(
                        jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
