package ar.edu.utn.frba.ddsi.logisticaservice.repositories.inMemory;

import ar.edu.utn.frba.ddsi.logisticaservice.repositories.CallBackRepository;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class CallBackRepositoryInMemory implements CallBackRepository {

    private final Set<String> eventIds = ConcurrentHashMap.newKeySet();

    public boolean registrarSiNoExiste(String eventId) {
        return eventIds.add(eventId);
    }
}
