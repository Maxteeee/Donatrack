package ar.edu.utn.frba.ddsi.donaciones.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration(proxyBeanMethods = false)
public class GraphQlCostosConfig {
    @Bean
    @Order(0)
    public LimitesConsultaGraphQlInstrumentation limitesConsultaGraphQlInstrumentation() {
        return new LimitesConsultaGraphQlInstrumentation();
    }
}
