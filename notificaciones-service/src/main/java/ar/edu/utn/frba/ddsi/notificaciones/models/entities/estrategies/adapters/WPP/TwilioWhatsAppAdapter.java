package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TwilioWhatsAppAdapter implements WhatsAppAdapter {
    private final String accountSid;
    private final String authToken;
    private final String numeroTwilioWhatsApp;

    public TwilioWhatsAppAdapter(String accountSid, String authToken, String numeroTwilioWhatsApp) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.numeroTwilioWhatsApp = numeroTwilioWhatsApp;
    }

    @Override
    public void enviarWhatsApp(String telefonoDestino, String mensaje) throws Exception {
        validarConfiguracion();
        Twilio.init(accountSid, authToken);
        Message message =
                Message.creator(
                                new PhoneNumber("whatsapp:" + telefonoDestino),
                                new PhoneNumber(numeroTwilioWhatsApp),
                                mensaje)
                        .create();

        log.debug("WhatsApp aceptado por Twilio: proveedorId={}", message.getSid());
    }

    private void validarConfiguracion() {
        if (estaVacio(accountSid) || estaVacio(authToken) || estaVacio(numeroTwilioWhatsApp)) {
            throw new IllegalStateException(
                    "Faltan TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN o TWILIO_WHATSAPP_FROM");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
