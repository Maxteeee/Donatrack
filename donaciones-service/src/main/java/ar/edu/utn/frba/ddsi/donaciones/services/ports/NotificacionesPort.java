package ar.edu.utn.frba.ddsi.donaciones.services.ports;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;

public interface NotificacionesPort {
    void enviarNotificacion(Donante donante, ContenidoNotificacionDTO contenido);

    void enviarNotificacion(
            EntidadBeneficiaria entidadBeneficiaria, ContenidoNotificacionDTO contenido);

    void sincronizarContactoDonante(Donante donante);

    void sincronizarContactoEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria);
}
