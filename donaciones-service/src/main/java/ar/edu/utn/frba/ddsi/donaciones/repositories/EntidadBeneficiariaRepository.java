package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EntidadBeneficiariaRepository extends JpaRepository<EntidadBeneficiaria, Long> {

    default Optional<EntidadBeneficiaria> buscarPorId(Long id) {
        return findById(id);
    }

    @Query(
            "SELECT e FROM EntidadBeneficiaria e JOIN e.representantes r WHERE r.usuarioAuthId = :usuarioAuthId")
    List<EntidadBeneficiaria> buscarPorUsuarioAuthId(@Param("usuarioAuthId") Long usuarioAuthId);

    default EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
        return save(entidad);
    }

    default void eliminar(Long id) {
        deleteById(id);
    }

    default List<EntidadBeneficiaria> obtenerTodas() {
        return findAll();
    }

    default long contarTodas() {
        return count();
    }
}
