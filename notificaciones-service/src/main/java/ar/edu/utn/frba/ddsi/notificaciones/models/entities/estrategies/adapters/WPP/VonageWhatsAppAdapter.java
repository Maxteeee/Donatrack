package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP;

import com.vonage.client.VonageClient;
import com.vonage.client.messages.whatsapp.WhatsappTextRequest;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class VonageWhatsAppAdapter implements WhatsAppAdapter {
    private final String apiKey;
    private final String apiSecret;
    private final String numeroVonageWhatsApp;

    public VonageWhatsAppAdapter(String apiKey, String apiSecret, String numeroVonageWhatsApp) {
        this.apiKey = apiKey;
        this.apiSecret = apiSecret;
        this.numeroVonageWhatsApp = numeroVonageWhatsApp;
    }

    @Override
    public void enviarWhatsApp(String telefonoDestino, String mensaje) throws Exception {
        validarConfiguracion();
        VonageClient client = VonageClient.builder().apiKey(apiKey).apiSecret(apiSecret).build();

        WhatsappTextRequest request =
                WhatsappTextRequest.builder()
                        .from(numeroVonageWhatsApp)
                        .to(telefonoDestino)
                        .text(mensaje)
                        .build();

        client.getMessagesClient().sendMessage(request);
        log.debug("WhatsApp aceptado por Vonage");
    }

    private void validarConfiguracion() {
        if (estaVacio(apiKey) || estaVacio(apiSecret) || estaVacio(numeroVonageWhatsApp)) {
            throw new IllegalStateException(
                    "Faltan VONAGE_API_KEY, VONAGE_API_SECRET o VONAGE_WHATSAPP_FROM");
        }
    }

    private boolean estaVacio(String valor) {
        return valor == null || valor.isBlank();
    }
}
