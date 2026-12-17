package ar.edu.utn.frba.ddsi.notificaciones.models.entities.estrategies.adapters.WPP;

public interface WhatsAppAdapter {
    void enviarWhatsApp(String telefonoDestino, String mensaje) throws Exception;
}
