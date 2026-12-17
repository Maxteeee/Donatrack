package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubcategoriasRepository extends JpaRepository<SubCategoria, Long> {

    default Optional<SubCategoria> buscarPorId(Long id) {
        return findById(id);
    }

    @Query(
            "SELECT s FROM SubCategoria s WHERE (:nombre IS NULL OR LOWER(s.nombre) LIKE LOWER(CONCAT('%', :nombre, '%'))) AND (:categoriaId IS NULL OR s.categoria.id = :categoriaId)")
    Page<SubCategoria> buscar(
            @Param("nombre") String nombre,
            @Param("categoriaId") Long categoriaId,
            Pageable pageable);

    default SubCategoria guardar(SubCategoria subCategoria) {
        return save(subCategoria);
    }

    /**
     * El nombre de la subcategoría es único dentro de su categoría, sin distinguir mayúsculas de
     * minúsculas. Dos categorías distintas pueden tener cada una su "Arroz".
     */
    boolean existsByNombreIgnoreCaseAndCategoria_Id(String nombre, Long categoriaId);

    /** Igual que el anterior, pero ignora la subcategoría que se está editando. */
    boolean existsByNombreIgnoreCaseAndCategoria_IdAndIdNot(
            String nombre, Long categoriaId, Long id);
}
