package ar.edu.utn.frba.ddsi.frontend.models.enums;

/**
 * Motivo por el que se le pide al usuario que vuelva a iniciar sesión.
 *
 * <p>Viaja como parámetro de la URL del login para que la pantalla diga exactamente qué pasó en
 * lugar de repetir el mismo texto para los dos casos.
 */
public enum MotivoAcceso {
    SESION_REQUERIDA("Esta sección es privada. Iniciá sesión con tu cuenta para verla."),
    SESION_VENCIDA(
            "Tu sesión expiró por inactividad. Volvé a iniciar sesión para seguir donde estabas.");

    private final String mensaje;

    MotivoAcceso(String mensaje) {
        this.mensaje = mensaje;
    }

    public String mensaje() {
        return mensaje;
    }

    /**
     * Traduce el parámetro de la URL a un motivo conocido. Un valor desconocido (o inventado por el
     * usuario) devuelve null y el login se muestra sin aviso.
     */
    public static MotivoAcceso desde(String valor) {
        if (valor == null) {
            return null;
        }
        for (MotivoAcceso motivo : values()) {
            if (motivo.name().equalsIgnoreCase(valor.trim())) {
                return motivo;
            }
        }
        return null;
    }
}
