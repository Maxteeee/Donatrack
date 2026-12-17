package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.RutaRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary
public class MongoRutaRepository implements RutaRepository {

    private final Datastore datastore;

    public MongoRutaRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public Ruta guardar(Ruta ruta) {
        return datastore.save(ruta);
    }

    @Override
    public Optional<Ruta> buscarPorId(String id) {
        return Optional.ofNullable(
                datastore.find(Ruta.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public List<Ruta> obtenerTodas() {
        try (var cursor = datastore.find(Ruta.class).iterator()) {
            return cursor.toList();
        }
    }

    @Override
    public void eliminarPorId(String id) {
        datastore.find(Ruta.class).filter(Filters.eq("_id", id)).delete();
    }

    @Override
    public List<Ruta> obtenerPorCamionId(String camionId) {
        try (var cursor =
                datastore.find(Ruta.class).filter(Filters.eq("camionId", camionId)).iterator()) {
            return cursor.toList();
        }
    }
}
