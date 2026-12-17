package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import ar.edu.utn.frba.ddsi.notificaciones.config.ProveedoresNotificacionProperties;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionMail;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionSMS;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.EstrategiaNotificacionWhatsApp;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.IEstrategiaNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS.TwilioSmsAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS.VonageSmsAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP.TwilioWhatsAppAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP.VonageWhatsAppAdapter;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class NotiSender {

    private Map<TipoMedio, IEstrategiaNotificacion> iEstrategiasNotificacion = new HashMap<>();

    NotiSender(Map<TipoMedio, IEstrategiaNotificacion> estrategias) {
        this.iEstrategiasNotificacion = estrategias;
    }

    public NotiSender(ProveedoresNotificacionProperties properties) {
        ProveedoresNotificacionProperties.TwilioProperties twilio = properties.twilio();
        ProveedoresNotificacionProperties.VonageProperties vonage = properties.vonage();
        ProveedoresNotificacionProperties.MailProperties mail = properties.mail();

        TwilioSmsAdapter twilioSms =
                new TwilioSmsAdapter(twilio.accountSid(), twilio.authToken(), twilio.smsFrom());
        VonageSmsAdapter vonageSms =
                new VonageSmsAdapter(vonage.apiKey(), vonage.apiSecret(), vonage.smsFrom());
        iEstrategiasNotificacion.put(
                TipoMedio.TELEFONO, new EstrategiaNotificacionSMS(twilioSms, vonageSms));

        TwilioWhatsAppAdapter twilioWpp =
                new TwilioWhatsAppAdapter(
                        twilio.accountSid(), twilio.authToken(), twilio.whatsappFrom());
        VonageWhatsAppAdapter vonageWpp =
                new VonageWhatsAppAdapter(
                        vonage.apiKey(), vonage.apiSecret(), vonage.whatsappFrom());
        iEstrategiasNotificacion.put(
                TipoMedio.WHATSAPP, new EstrategiaNotificacionWhatsApp(twilioWpp, vonageWpp));

        iEstrategiasNotificacion.put(
                TipoMedio.EMAIL,
                new EstrategiaNotificacionMail(mail.username(), mail.password(), mail.from()));
    }

    public void enviarNotificacion(Notificacion notificacion) {

        if (notificacion.getMedio() == null) return;
        TipoMedio medioElegido = notificacion.getMedio().getTipo();
        IEstrategiaNotificacion estrategia = iEstrategiasNotificacion.get(medioElegido);

        if (estrategia == null) {
            log.warn(
                    "Sin estrategia de envío; aviso conservado en bandeja: notificacionId={}, medio={}",
                    notificacion.getId(),
                    medioElegido);
            return;
        }

        try {
            if (estrategia.enviar(notificacion)) {
                notificacion.marcarComoEnviada();
            }
        } catch (RuntimeException e) {
            log.warn(
                    "Falló el envío externo; aviso conservado en bandeja: notificacionId={}",
                    notificacion.getId(),
                    e);
        }
    }
}
