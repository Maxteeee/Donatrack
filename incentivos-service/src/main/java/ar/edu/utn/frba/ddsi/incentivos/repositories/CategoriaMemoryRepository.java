package ar.edu.utn.frba.ddsi.incentivos.repositories;
/*
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class CategoriaMemoryRepository {

    private final List<Categoria> categorias = new ArrayList<>();

    private Long generadorId = 1L;

    public Optional<Categoria> obtenerLaPrimera() {
        return categorias.stream().findFirst();
    }

    public List<Categoria> findAll() {
        return new ArrayList<>(categorias);
    }

    public Optional<Categoria> findByNombre(String nombre) {
        return categorias.stream()
                .filter(c -> c.getNombre().equals(nombre))
                .findFirst();
    }

    public Optional<Categoria> findById(Long id) {
        return categorias.stream()
                .filter(c -> c.getId().equals(id))
                .findFirst();
    }

    public Categoria save(Categoria categoria) {
        if (categoria.getId() == null) {
            categoria.setId(generadorId++);
        }
        deleteById(categoria.getId());
        categorias.add(categoria);
        return categoria;
    }

    public void deleteById(Long id) {
        categorias.removeIf(c -> c.getId().equals(id));
    }
}*/
