package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.enums.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logisticaservice.repositories.EntregaRepository;
import com.mongodb.client.model.ReturnDocument;
import dev.morphia.Datastore;
import dev.morphia.ModifyOptions;
import dev.morphia.query.filters.Filters;
import dev.morphia.query.updates.UpdateOperators;
import java.util.List;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary
public class MongoEntregaRepository implements EntregaRepository {

    private final Datastore datastore;

    public MongoEntregaRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public Entrega guardar(Entrega entrega) {
        if (entrega.getId() == null) {
            entrega.setId(generarSiguienteEntregaId());
        }
        return datastore.save(entrega);
    }

    private Long generarSiguienteEntregaId() {
        Counter counter =
                datastore
                        .find(Counter.class)
                        .filter(Filters.eq("_id", "entrega"))
                        .modify(
                                new ModifyOptions()
                                        .upsert(true)
                                        .returnDocument(ReturnDocument.AFTER),
                                UpdateOperators.inc("seq", 1));
        return counter.getSeq();
    }

    @Override
    public Optional<Entrega> buscarPorId(Long id) {
        return Optional.ofNullable(
                datastore.find(Entrega.class).filter(Filters.eq("_id", id)).first());
    }

    @Override
    public List<Entrega> obtenerTodas() {
        try (var cursor = datastore.find(Entrega.class).iterator()) {
            return cursor.toList();
        }
    }

    @Override
    public void eliminarPorId(Long id) {
        datastore.find(Entrega.class).filter(Filters.eq("_id", id)).delete();
    }

    @Override
    public List<Entrega> obtenerPorEstado(EstadoEntrega estado) {
        try (var cursor =
                datastore.find(Entrega.class).filter(Filters.eq("estado", estado)).iterator()) {
            return cursor.toList();
        }
    }

    @Override
    public List<Entrega> buscarPorIds(List<Long> ids) {
        try (var cursor = datastore.find(Entrega.class).filter(Filters.in("_id", ids)).iterator()) {
            return cursor.toList();
        }
    }

    @Override
    public List<Entrega> buscarEnTrasladoPorDonaciones(List<Long> donacionIds) {
        if (donacionIds.isEmpty()) return List.of();
        try (var cursor =
                datastore
                        .find(Entrega.class)
                        .filter(
                                Filters.eq("estado", EstadoEntrega.EN_TRASLADO),
                                Filters.in("donaciones.donacionId", donacionIds))
                        .iterator()) {
            return cursor.toList();
        }
    }
}
