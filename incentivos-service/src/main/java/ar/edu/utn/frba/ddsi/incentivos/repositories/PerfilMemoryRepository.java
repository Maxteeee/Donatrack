package ar.edu.utn.frba.ddsi.incentivos.repositories;

/*
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class PerfilMemoryRepository {

    private final Map<Long, Perfil> perfiles = new ConcurrentHashMap<>();

    public Optional<Perfil> findById(Long id) {
        return Optional.ofNullable(perfiles.get(id));
    }

    public Perfil save(Perfil perfil) {
        perfiles.put(perfil.getDonanteId(), perfil);
        return perfil;
    }

    public List<Perfil> findAll() {
        return List.copyOf(perfiles.values());
    }
}*/
