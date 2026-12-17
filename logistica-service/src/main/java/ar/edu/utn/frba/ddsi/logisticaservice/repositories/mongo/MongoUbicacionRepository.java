package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ubicacion;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.UbicacionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary // Para que Spring elija esta implementación sobre la de memoria
public class MongoUbicacionRepository implements UbicacionRepository {

    private final Datastore datastore;

    public MongoUbicacionRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public void save(Ubicacion ubicacion) {

        datastore.save(ubicacion);
    }

    @Override
    public Optional<Ubicacion> findByCamionId(String camionId) {
        return Optional.ofNullable(
                datastore.find(Ubicacion.class).filter(Filters.eq("_id", camionId)).first());
    }

    @Override
    public List<Ubicacion> findAll() {
        try (var cursor = datastore.find(Ubicacion.class).iterator()) {
            return cursor.toList();
        }
    }
}
