package ar.edu.utn.frba.ddsi.logisticaservice.services;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntregaEntidadDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Donacion;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Entregas que tienen como destino a una entidad beneficiaria, en cualquier estado. */
@Service
public class EntregasEntidadService {
    private final EntregaRepository entregas;

    public EntregasEntidadService(EntregaRepository entregas) {
        this.entregas = entregas;
    }

    public List<EntregaEntidadDTO> obtenerPorEntidad(Long entidadId) {
        return entregas.obtenerTodas().stream()
                .filter(
                        entrega ->
                                entrega.getEntidad() != null
                                        && Objects.equals(
                                                entrega.getEntidad().getIdExterno(), entidadId))
                .sorted(Comparator.comparing(Entrega::getId))
                .map(
                        entrega ->
                                new EntregaEntidadDTO(
                                        entrega.getId(),
                                        entrega.getEstado() == null
                                                ? null
                                                : entrega.getEstado().name(),
                                        entrega.getDonaciones() == null
                                                ? List.of()
                                                : entrega.getDonaciones().stream()
                                                        .map(Donacion::getDonacionId)
                                                        .toList(),
                                        entrega.getFotos() == null
                                                ? List.of()
                                                : List.copyOf(entrega.getFotos())))
                .toList();
    }
}
