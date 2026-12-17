package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.SMS;

public interface SmsAdapter {
    void enviarSms(String numero, String mensaje) throws Exception;
}
