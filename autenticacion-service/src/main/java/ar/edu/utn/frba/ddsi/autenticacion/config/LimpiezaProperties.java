package ar.edu.utn.frba.ddsi.autenticacion.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.limpieza")
public record LimpiezaProperties(int pendientesHoras) {}
