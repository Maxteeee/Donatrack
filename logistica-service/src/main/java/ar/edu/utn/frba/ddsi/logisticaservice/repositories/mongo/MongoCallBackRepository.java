package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CallBackRepository;
import com.mongodb.MongoWriteException;
import dev.morphia.Datastore;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Repository;

@Repository
@Primary
public class MongoCallBackRepository implements CallBackRepository {

    private static final int DUPLICATE_KEY_ERROR_CODE = 11000;

    private final Datastore datastore;

    public MongoCallBackRepository(Datastore datastore) {
        this.datastore = datastore;
    }

    @Override
    public boolean registrarSiNoExiste(String eventId) {
        try {
            datastore.insert(new CallbackEvent(eventId));
            return true;
        } catch (MongoWriteException e) {
            if (e.getError().getCode() == DUPLICATE_KEY_ERROR_CODE) {
                return false;
            }
            throw e;
        }
    }
}
