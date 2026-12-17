package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Le envía a cada donante importado sus credenciales de acceso. Todas las cuentas importadas
 * comparten la contraseña inicial, por eso el aviso le pide cambiarla al ingresar.
 *
 * <p>Se invoca dentro de la transacción que completa la fila: el aviso queda en el outbox junto con
 * ese cambio, de modo que no se pierde ni se duplica aunque Notificaciones esté caído.
 */
@Component
public class AvisoBienvenidaImportacion {
    static final String TITULO = "Tu cuenta en DonaTrack";

    private final NotificacionesPort notificaciones;
    private final DonanteRepository donantes;
    private final String passwordInicial;

    public AvisoBienvenidaImportacion(
            NotificacionesPort notificaciones,
            DonanteRepository donantes,
            @Value("${app.usuarios.password-inicial}") String passwordInicial) {
        this.notificaciones = notificaciones;
        this.donantes = donantes;
        this.passwordInicial = passwordInicial;
    }

    public void enviar(ImportacionFila fila) {
        notificaciones.enviarNotificacion(
                donantes.getReferenceById(fila.getDonanteId()),
                new ContenidoNotificacionDTO(
                        TipoNotificacion.BIENVENIDA, TITULO, mensaje(fila), Instant.now()));
    }

    String mensaje(ImportacionFila fila) {
        return "¡Hola, "
                + fila.getNombre()
                + "! Ya tenés tu cuenta en DonaTrack para seguir tus donaciones. Ingresá con tu"
                + " correo "
                + fila.getEmail()
                + " y la contraseña temporal "
                + passwordInicial
                + ". Por seguridad, cambiala apenas ingreses desde la opción «Cambiar contraseña»"
                + " del menú.";
    }
}
