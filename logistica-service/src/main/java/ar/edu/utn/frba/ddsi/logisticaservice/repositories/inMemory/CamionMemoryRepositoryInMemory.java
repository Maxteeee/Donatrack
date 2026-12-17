package ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class CamionMemoryRepositoryInMemory implements CamionRepository {

    // Camion.id se mantiene String para compatibilidad con servicio externo de routing
    private final List<Camion> camiones = new ArrayList<>();

    public List<Camion> findAll() {
        return new ArrayList<>(camiones);
    }

    public Optional<Camion> findById(String id) {
        return camiones.stream().filter(c -> c.getId().equals(id)).findFirst();
    }

    public Optional<Camion> findByChoferId(String choferId) {
        return camiones.stream()
                .filter(c -> java.util.Objects.equals(c.getChoferId(), choferId))
                .findFirst();
    }

    public Camion save(Camion camion) {
        deleteById(camion.getId());
        camiones.add(camion);
        return camion;
    }

    public void deleteById(String id) {
        camiones.removeIf(c -> c.getId().equals(id));
    }

    public boolean existsByPatente(String patente) {
        return camiones.stream().anyMatch(c -> c.getPatente().equalsIgnoreCase(patente));
    }
}
