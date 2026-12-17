package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP.WhatsAppAdapter;
import ar.edu.utn.frba.ddsi.notificaciones.utils.TelefonoUtils;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class EstrategiaNotificacionWhatsApp implements IEstrategiaNotificacion {

    private final WhatsAppAdapter adapterPrincipal;
    private final WhatsAppAdapter adapterRespaldo;

    public EstrategiaNotificacionWhatsApp(
            WhatsAppAdapter adapterPrincipal, WhatsAppAdapter adapterRespaldo) {
        this.adapterPrincipal = adapterPrincipal;
        this.adapterRespaldo = adapterRespaldo;
    }

    @Override
    public boolean enviar(Notificacion notificacion) {
        String telefonoDestino = TelefonoUtils.normalizar(notificacion.getMedio().getValor());
        String mensaje = notificacion.getMensaje();

        try {
            adapterPrincipal.enviarWhatsApp(telefonoDestino, mensaje);
            return true;

        } catch (Exception e) {
            log.warn(
                    "Proveedor principal WhatsApp falló; se intenta respaldo: notificacionId={}, errorTipo={}",
                    notificacion.getId(),
                    e.getClass().getSimpleName());

            try {
                adapterRespaldo.enviarWhatsApp(telefonoDestino, mensaje);
                return true;

            } catch (Exception ex) {
                log.warn(
                        "Ningún proveedor WhatsApp aceptó el aviso; se conserva en bandeja: notificacionId={}, errorTipo={}",
                        notificacion.getId(),
                        ex.getClass().getSimpleName());
                return false;
            }
        }
    }
}
