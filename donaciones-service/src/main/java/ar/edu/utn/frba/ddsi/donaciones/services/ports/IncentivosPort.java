package ar.edu.utn.frba.ddsi.donaciones.services.ports;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ConfirmarDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.DatosDonacionDTO;

public interface IncentivosPort {
    void notificarNuevoDonante(Long donante_id, String nombre);

    void enviarNuevaDonacion(Long donante_id, DatosDonacionDTO datos);

    void enviarDonacionExitosa(Long donante_id, ConfirmarDonacionDTO datos);
}
