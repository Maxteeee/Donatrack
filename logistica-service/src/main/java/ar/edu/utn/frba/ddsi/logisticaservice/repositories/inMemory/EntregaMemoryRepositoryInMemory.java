package ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logisticaservice.utils.GeneradorIdSecuencial;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class EntregaMemoryRepositoryInMemory implements EntregaRepository {

    private final Map<Long, Entrega> entregas = new HashMap<>();
    private final GeneradorIdSecuencial generadorId = new GeneradorIdSecuencial();

    @Override
    public Entrega guardar(Entrega entrega) {
        if (entrega.getId() == null) {
            entrega.setId(generadorId.generar());
        }
        entregas.put(entrega.getId(), entrega);
        return entrega;
    }

    @Override
    public Optional<Entrega> buscarPorId(Long id) {
        return Optional.ofNullable(entregas.get(id));
    }

    @Override
    public List<Entrega> obtenerTodas() {
        return new ArrayList<>(entregas.values());
    }

    @Override
    public List<Entrega> obtenerPorEstado(EstadoEntrega estado) {

        return entregas.values().stream().filter(entrega -> entrega.getEstado() == estado).toList();
    }

    @Override
    public void eliminarPorId(Long id) {
        entregas.remove(id);
    }

    @Override
    public List<Entrega> buscarPorIds(List<Long> ids) {
        return entregas.values().stream().filter(entrega -> ids.contains(entrega.getId())).toList();
    }

    @Override
    public List<Entrega> buscarEnTrasladoPorDonaciones(List<Long> donacionIds) {
        return entregas.values().stream()
                .filter(e -> e.getEstado() == EstadoEntrega.EN_TRASLADO)
                .filter(
                        e ->
                                e.getDonaciones().stream()
                                        .anyMatch(d -> donacionIds.contains(d.getDonacionId())))
                .toList();
    }
}
