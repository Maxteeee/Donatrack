package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoriasRepository extends JpaRepository<Categoria, Long> {

    default Optional<Categoria> buscarPorId(Long id) {
        return findById(id);
    }

    /**
     * El panel de administración pide el catálogo entero (sin filtro), así que el nombre puede
     * venir null. Sin la guarda del {@code :nombre IS NULL}, CONCAT devuelve null, el LIKE queda en
     * unknown y la consulta no trae ninguna fila. Misma forma que {@link
     * SubcategoriasRepository#buscar}.
     */
    @Query(
            "SELECT c FROM Categoria c WHERE (:nombre IS NULL OR LOWER(c.nombre) LIKE LOWER(CONCAT('%', :nombre, '%')))")
    Page<Categoria> buscar(@Param("nombre") String nombre, Pageable pageable);

    default Categoria guardar(Categoria categoria) {
        return save(categoria);
    }

    /** El nombre de la categoría es único, sin distinguir mayúsculas de minúsculas. */
    boolean existsByNombreIgnoreCase(String nombre);

    /** Igual que el anterior, pero ignora la categoría que se está editando. */
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);
}
