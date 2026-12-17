package ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import java.util.*;
import org.springframework.stereotype.Repository;

@Repository
public class RutaMemoryRepositoryInMemory implements RutaRepository {

    private final Map<String, Ruta> rutas = new HashMap<>();

    @Override
    public Ruta guardar(Ruta ruta) {
        rutas.put(ruta.getId(), ruta);
        return ruta;
    }

    @Override
    public Optional<Ruta> buscarPorId(String id) {
        return Optional.ofNullable(rutas.get(id));
    }

    @Override
    public List<Ruta> obtenerTodas() {
        return new ArrayList<>(rutas.values());
    }

    @Override
    public void eliminarPorId(String id) {
        rutas.remove(id);
    }

    @Override
    public List<Ruta> obtenerPorCamionId(String camionId) {
        return rutas.values().stream().filter(ruta -> camionId.equals(ruta.getCamionId())).toList();
    }
}
