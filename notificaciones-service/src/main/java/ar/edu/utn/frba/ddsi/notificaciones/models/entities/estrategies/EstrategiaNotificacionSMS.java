package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS.SmsAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.utils.TelefonoUtils;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EstrategiaNotificacionSMS implements IEstrategiaNotificacion {

    private final SmsAdapter adapterPrincipal;
    private final SmsAdapter adapterRespaldo;

    // Se los inyectamos por constructor
    public EstrategiaNotificacionSMS(SmsAdapter adapterPrincipal, SmsAdapter adapterRespaldo) {
        this.adapterPrincipal = adapterPrincipal;
        this.adapterRespaldo = adapterRespaldo;
    }

    @Override
    public boolean enviar(Notificacion notificacion) {
        String telefonoDestino = TelefonoUtils.normalizar(notificacion.getMedio().getValor());
        String mensaje = notificacion.getMensaje();

        try {
            // primer intento con twilio
            adapterPrincipal.enviarSms(telefonoDestino, mensaje);
            return true;

        } catch (Exception e) {
            log.warn(
                    "Proveedor principal SMS falló; se intenta respaldo: notificacionId={}, errorTipo={}",
                    notificacion.getId(),
                    e.getClass().getSimpleName());

            try {
                // si falla twilio
                adapterRespaldo.enviarSms(telefonoDestino, mensaje);
                log.debug(
                        "SMS aceptado por proveedor de respaldo: notificacionId={}",
                        notificacion.getId());
                return true;

            } catch (Exception ex) {
                // si fallan las dos
                log.warn(
                        "Ningún proveedor SMS aceptó el aviso; se conserva en bandeja: notificacionId={}, errorTipo={}",
                        notificacion.getId(),
                        ex.getClass().getSimpleName());
                return false;
            }
        }
    }
}
