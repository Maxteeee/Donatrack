package ar.edu.utn.frba.ddsi.incentivos.repositories;
/*
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class MisionMemoryRepository {

    private final List<Mision> misiones = new ArrayList<>();

    private Long generadorId = 1L;

    public List<Mision> findAll() {
        return new ArrayList<>(misiones);
    }

    public Optional<Mision> findById(Long id) {
        return misiones.stream()
                .filter(m -> m.getId().equals(id))
                .findFirst();
    }

    public Mision save(Mision mision) {
        if (mision.getId() == null) {
            mision.setId(generadorId++);
        }
        deleteById(mision.getId());
        misiones.add(mision);
        return mision;
    }

    public void deleteById(Long id) {
        misiones.removeIf(m -> m.getId().equals(id));
    }
}*/
