package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Notificaciones.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@AllArgsConstructor
public class NotificacionLogisticaService {
    private final DonacionSegmentadaRepository donaciones;
    private final EntidadBeneficiariaRepository entidades;
    private final NotificacionesPort notificaciones;

    @Transactional
    public void notificarEntrega(NotificacionEntregaRequestDTO request) {
        var ids = new LinkedHashSet<>(request.donacionIds());
        var segmentos = donaciones.buscarConDonantePorIds(ids);
        // Resolver todas las referencias antes de publicar, sin elegir solo la primera donación.
        if (segmentos.size() != ids.size()) {
            throw new NotFoundException("No se encontraron todas las donaciones de la entrega");
        }
        var entidad =
                entidades
                        .buscarPorId(request.entidadId())
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontró la entidad de la entrega"));
        var destinatarios = new LinkedHashMap<Long, Donante>();
        segmentos.forEach(
                segmento ->
                        destinatarios.putIfAbsent(
                                segmento.getDonante().getId(), segmento.getDonante()));
        var contenido =
                new ContenidoNotificacionDTO(
                        request.tipo(),
                        request.titulo(),
                        request.mensaje(),
                        request.fechaEmision());
        destinatarios
                .values()
                .forEach(donante -> notificaciones.enviarNotificacion(donante, contenido));
        notificaciones.enviarNotificacion(entidad, contenido);
    }
}
