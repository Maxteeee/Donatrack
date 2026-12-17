package ar.edu.utn.frba.ddsi.logisticaservice.repositories;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ubicacion;
import java.util.List;
import java.util.Optional;

public interface UbicacionRepository {

    void save(Ubicacion ubicacion);

    Optional<Ubicacion> findByCamionId(String camionId);

    List<Ubicacion> findAll();
}
