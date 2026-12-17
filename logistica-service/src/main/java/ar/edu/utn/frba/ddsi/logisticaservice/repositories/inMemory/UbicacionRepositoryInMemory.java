package ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ubicacion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.UbicacionRepository;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class UbicacionRepositoryInMemory implements UbicacionRepository {

    private final Map<String, Ubicacion> ubicaciones = new ConcurrentHashMap<>();

    public void save(Ubicacion ubicacion) {
        ubicaciones.put(ubicacion.getCamionId(), ubicacion);
    }

    public Optional<Ubicacion> findByCamionId(String camionId) {
        return Optional.ofNullable(ubicaciones.get(camionId));
    }

    public List<Ubicacion> findAll() {
        return new ArrayList<>(ubicaciones.values());
    }
}
