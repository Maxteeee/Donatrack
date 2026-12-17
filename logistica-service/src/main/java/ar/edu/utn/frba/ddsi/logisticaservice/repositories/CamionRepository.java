package ar.edu.utn.frba.ddsi.logisticaservice.repositories;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import java.util.List;
import java.util.Optional;

public interface CamionRepository {
    List<Camion> findAll();

    Optional<Camion> findById(String id);

    Optional<Camion> findByChoferId(String choferId);

    Camion save(Camion camion);

    void deleteById(String id);

    boolean existsByPatente(String patente);
}
