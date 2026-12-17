package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Camion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CamionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary
public class MongoCamionRepository implements CamionRepository {

    private final Datastore datastore;

    public MongoCamionRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public List<Camion> findAll() {
        try (var cursor = datastore.find(Camion.class).iterator()) {
            return cursor.toList();
        }
    }

    @Override
    public Optional<Camion> findById(String id) {
        return Optional.ofNullable(
                datastore.find(Camion.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public Optional<Camion> findByChoferId(String choferId) {
        return Optional.ofNullable(
                datastore.find(Camion.class).filter(Filters.eq("choferId", choferId)).first());
    }

    @Override
    public Camion save(Camion camion) {
        return datastore.save(camion);
    }

    @Override
    public void deleteById(String id) {
        datastore.find(Camion.class).filter(Filters.eq("_id", id)).delete();
    }

    @Override
    public boolean existsByPatente(String patente) {
        Pattern patentePattern = Pattern.compile("^" + Pattern.quote(patente) + "$");
        return datastore
                        .find(Camion.class)
                        .filter(Filters.regex("patente", patentePattern).caseInsensitive())
                        .first()
                != null;
    }
}
