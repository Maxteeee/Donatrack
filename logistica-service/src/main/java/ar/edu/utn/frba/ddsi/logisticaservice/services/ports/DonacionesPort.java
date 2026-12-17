package ar.edu.utn.frba.ddsi.logisticaservice.services.ports;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.ActualizarEstadoDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.DonacionAsignadaDTO;
import java.util.List;

public interface DonacionesPort {
    List<DonacionAsignadaDTO> obtenerDonacionesAsignadas();

    void cambiarEstado(Long id, ActualizarEstadoDonacionRequestDTO request);

    void cambiarEstadoEnMasa(
            List<Long> donaciones, String evento, String motivo, Long necesidadId, Long entidadId);

    void enviarNotificacionDeEntrega(NotificacionEntregaRequestDTO request);
}
