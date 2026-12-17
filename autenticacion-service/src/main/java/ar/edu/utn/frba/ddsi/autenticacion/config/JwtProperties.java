package ar.edu.utn.frba.ddsi.autenticacion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret, long accessTokenExpirationMinutes, long refreshTokenExpirationDays) {}
