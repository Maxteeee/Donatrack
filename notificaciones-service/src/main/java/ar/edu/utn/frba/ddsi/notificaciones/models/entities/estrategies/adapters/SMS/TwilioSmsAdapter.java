package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TwilioSmsAdapter implements SmsAdapter {
    private final String accountSid;
    private final String authToken;
    private final String numeroTwilioSms;

    public TwilioSmsAdapter(String accountSid, String authToken, String numeroTwilioSms) {
        this.accountSid = accountSid;
        this.authToken = authToken;
        this.numeroTwilioSms = numeroTwilioSms;
    }

    @Override
    public void enviarSms(String telefonoDestino, String mensaje) throws Exception {
        validarConfiguracion();
        Twilio.init(accountSid, authToken);
        Message message =
                Message.creator(
                                new PhoneNumber(telefonoDestino),
                                new PhoneNumber(numeroTwilioSms),
                                mensaje)
                        .create();

        log.debug("SMS aceptado por Twilio: proveedorId={}", message.getSid());
    }

    private void validarConfiguracion() {
        if (estaVacio(accountSid) || estaVacio(authToken) || estaVacio(numeroTwilioSms)) {
            throw new IllegalStateException(
                    "Faltan TWILIO_ACCOUNT_SID, TWILIO_AUTH_TOKEN o TWILIO_SMS_FROM");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
