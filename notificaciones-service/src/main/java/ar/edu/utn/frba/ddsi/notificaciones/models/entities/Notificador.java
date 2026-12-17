package ar.edu.utn.frba.ddsi.notificaciones.models.entities;

import ar.edu.utn.frba.ddsi.notificaciones.config.ProveedoresNotificacionProperties;
import java.util.function.Supplier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class Notificador {
    private final Supplier<NotiSender> sender;

    /** Los adaptadores externos se construyen al enviar, no al arrancar ni consultar contactos. */
    @Autowired
    public Notificador(ProveedoresNotificacionProperties properties) {
        this.sender = () -> new NotiSender(properties);
    }

    public Notificador(NotiSender sender) {
        this.sender = () -> sender;
    }

    public void notificar(Notificacion notificacion) {
        if (notificacion.getMedio() != null) sender.get().enviarNotificacion(notificacion);
    }
}
