package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NecesidadesRepository extends JpaRepository<Necesidad, Long> {

    default Necesidad guardar(Necesidad necesidad) {
        return save(necesidad);
    }

    @Query(
            "SELECT n FROM Necesidad n WHERE (:tipo IS NULL OR n.tipo = :tipo) AND (:subcategoriaId IS NULL OR n.subcategoria.id = :subcategoriaId)")
    Page<Necesidad> buscar(
            @Param("tipo") TipoNecesidad tipo,
            @Param("subcategoriaId") Long subcategoriaId,
            Pageable pageable);

    default Optional<Necesidad> buscarPorId(Long id) {
        return findById(id);
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM Necesidad n WHERE n.id = :id")
    Optional<Necesidad> buscarParaAsignar(@Param("id") Long id);

    List<Necesidad> findByTipo(TipoNecesidad tipo);

    default List<Necesidad> buscarRecurrentes() {
        return findByTipo(TipoNecesidad.RECURRENTE);
    }

    default void eliminarPorId(Long id) {
        deleteById(id);
    }
}
