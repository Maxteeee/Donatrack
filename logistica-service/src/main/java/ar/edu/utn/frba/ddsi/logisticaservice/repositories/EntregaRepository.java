package ar.edu.utn.frba.ddsi.logisticaservice.repositories;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import java.util.List;
import java.util.Optional;

public interface EntregaRepository {
    Entrega guardar(Entrega entrega);

    Optional<Entrega> buscarPorId(Long id);

    List<Entrega> obtenerTodas();

    void eliminarPorId(Long id);

    List<Entrega> obtenerPorEstado(EstadoEntrega estado);

    List<Entrega> buscarPorIds(List<Long> ids);

    List<Entrega> buscarEnTrasladoPorDonaciones(List<Long> donacionIds);
}
