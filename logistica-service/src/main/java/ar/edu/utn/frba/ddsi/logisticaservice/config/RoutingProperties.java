package ar.edu.utn.frba.ddsi.logisticaservice.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "routing")
public record RoutingProperties(
        String apiKey, String clientSecret, String callbackUrl, String baseUrl) {}
