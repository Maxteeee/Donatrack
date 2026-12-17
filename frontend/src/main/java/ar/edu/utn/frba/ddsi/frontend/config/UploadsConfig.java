package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.services.AlmacenImagenes;
import jakarta.servlet.MultipartConfigElement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UploadsConfig {
    private static final long MAXIMO_POR_PEDIDO = 45L * 1024 * 1024;

    @Bean
    public MultipartConfigElement multipartConfigElement() {
        return new MultipartConfigElement(
                "", AlmacenImagenes.MAXIMO_POR_FOTO, MAXIMO_POR_PEDIDO, 0);
    }
}
