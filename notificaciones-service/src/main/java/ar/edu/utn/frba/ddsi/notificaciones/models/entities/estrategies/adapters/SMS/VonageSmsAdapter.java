package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS;

import com.vonage.client.VonageClient;
import com.vonage.client.sms.MessageStatus;
import com.vonage.client.sms.SmsSubmissionResponse;
import com.vonage.client.sms.messages.TextMessage;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class VonageSmsAdapter implements SmsAdapter {

    private final String apiKey;
    private final String apiSecret;
    private final String remitente;

    public VonageSmsAdapter(String apiKey, String apiSecret, String remitente) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.remitente = remitente;
    }

    @Override
    public void enviarSms(String telefonoDestino, String mensaje) throws Exception {
        validarConfiguracion();
        VonageClient client = VonageClient.builder().apiKey(apiKey).apiSecret(apiSecret).build();

        TextMessage message = new TextMessage(remitente, telefonoDestino, mensaje);

        SmsSubmissionResponse response = client.getSmsClient().submitMessage(message);

        if (response.getMessages().get(0).getStatus() == MessageStatus.OK) {
            log.debug("SMS aceptado por Vonage");
        } else {
            String error = response.getMessages().get(0).getErrorText();
            throw new Exception("Vonage rechazó el envío: " + error);
        }
    }

    private void validarConfiguracion() {
        if (estaVacio(apiKey) || estaVacio(apiSecret) || estaVacio(remitente)) {
            throw new IllegalStateException(
                    "Faltan VONAGE_API_KEY, VONAGE_API_SECRET o VONAGE_SMS_FROM");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
