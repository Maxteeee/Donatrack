package ar.edu.utn.frba.ddsi.autenticacion.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/v3/api-docs")
                .allowedOrigins("http://localhost:8080")
                .allowedMethods("GET");

        registry.addMapping("/auth/**")
                .allowedOrigins("http://localhost:8084")
                .allowedMethods("GET", "POST", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders(
                        "Content-Type", "Authorization", InternalOrAdminAuthorizationManager.HEADER)
                .allowCredentials(true);
    }
}
