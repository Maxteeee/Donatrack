package ar.edu.utn.frba.ddsi.incentivos.repositories;
/*
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class InsigniaMemoryRepository {

    private final List<Insignia> insignias = new ArrayList<>();

    private Long generadorId = 1L;

    public List<Insignia> findAll() {
        return new ArrayList<>(insignias);
    }

    public Optional<Insignia> findById(Long id) {
        return insignias.stream()
                .filter(i -> i.getId().equals(id))
                .findFirst();
    }

    public Insignia save(Insignia insignia) {
        if (insignia.getId() == null) {
            insignia.setId(generadorId++);
        }
        deleteById(insignia.getId());
        insignias.add(insignia);
        return insignia;
    }

    public void deleteById(Long id) {
        insignias.removeIf(i -> i.getId().equals(id));
    }
}*/
