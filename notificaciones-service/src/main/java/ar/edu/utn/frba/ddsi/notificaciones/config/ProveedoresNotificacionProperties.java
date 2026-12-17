package ar.edu.utn.frba.ddsi.notificaciones.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.notificaciones")
public record ProveedoresNotificacionProperties(
        TwilioProperties twilio, VonageProperties vonage, MailProperties mail) {

    public record TwilioProperties(
            String accountSid, String authToken, String smsFrom, String whatsappFrom) {}

    public record VonageProperties(
            String apiKey, String apiSecret, String smsFrom, String whatsappFrom) {}

    public record MailProperties(String username, String password, String from) {}
}
