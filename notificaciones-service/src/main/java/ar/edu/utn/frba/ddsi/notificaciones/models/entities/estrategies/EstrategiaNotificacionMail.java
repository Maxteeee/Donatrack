package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import jakarta.mail.*;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EstrategiaNotificacionMail implements IEstrategiaNotificacion {

    // Dominios reservados para ejemplos y pruebas (RFC 2606 y 6761): nunca tienen un buzón real.
    // Los datos de demo y los CSV de prueba los usan; mandarles mails solo genera rebotes y consume
    // el cupo diario de la cuenta de envío.
    private static final List<String> DOMINIOS_DE_PRUEBA =
            List.of("example.com", "example.org", "example.net");
    private static final List<String> TERMINACIONES_DE_PRUEBA =
            List.of(".test", ".example", ".invalid", ".localhost");

    private final String username;
    private final String password;
    private final String remitente;

    public EstrategiaNotificacionMail(String username, String password, String remitente) {
        this.username = username;
        this.password = password == null ? null : password.replaceAll("\\s+", "");
        this.remitente = remitente;
    }

    @Override
    public boolean enviar(Notificacion notificacion) {
        if (esDireccionDePrueba(notificacion.getMedio().getValor())) {
            log.debug(
                    "Email a una dirección de prueba; aviso conservado en bandeja: notificacionId={}",
                    notificacion.getId());
            return false;
        }
        if (estaVacio(username) || estaVacio(password) || estaVacio(remitente)) {
            log.warn(
                    "Email sin configurar; aviso conservado en bandeja: notificacionId={}",
                    notificacion.getId());
            return false;
        }

        Properties prop = new Properties();
        prop.put("mail.smtp.host", "smtp.gmail.com");
        prop.put("mail.smtp.port", "587");
        prop.put("mail.smtp.auth", "true");
        prop.put("mail.smtp.starttls.enable", "true");

        Session session =
                Session.getInstance(
                        prop,
                        new Authenticator() {
                            protected PasswordAuthentication getPasswordAuthentication() {
                                return new PasswordAuthentication(username, password);
                            }
                        });

        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(remitente));
            message.setRecipients(
                    Message.RecipientType.TO,
                    InternetAddress.parse(notificacion.getMedio().getValor()));
            message.setSubject("Nueva Notificación - DonaTrack");
            message.setText(notificacion.getMensaje());

            Transport.send(message);

            log.debug("Email aceptado por SMTP: notificacionId={}", notificacion.getId());
            return true;

        } catch (Exception e) {
            log.warn(
                    "Email rechazado; aviso conservado en bandeja: notificacionId={}, errorTipo={}",
                    notificacion.getId(),
                    e.getClass().getSimpleName());
            return false;
        }
    }

    public static boolean esDireccionDePrueba(String direccion) {
        if (direccion == null) return false;
        int arroba = direccion.lastIndexOf('@');
        if (arroba < 0) return false;
        String dominio = direccion.substring(arroba + 1).trim().toLowerCase(Locale.ROOT);
        return DOMINIOS_DE_PRUEBA.stream()
                        .anyMatch(d -> dominio.equals(d) || dominio.endsWith("." + d))
                || TERMINACIONES_DE_PRUEBA.stream()
                        .anyMatch(t -> dominio.endsWith(t) || dominio.equals(t.substring(1)));
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
