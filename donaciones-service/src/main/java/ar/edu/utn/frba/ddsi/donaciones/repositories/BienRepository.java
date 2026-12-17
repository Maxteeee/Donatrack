package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * Consultas de solo lectura sobre los bienes. Permite responder preguntas que el resto del dominio
 * se hace sobre el catálogo, como qué subcategorías ya tienen bienes cargados y por lo tanto ya no
 * pueden cambiar su tipo de bien.
 */
public interface BienRepository extends Repository<Bien, Long> {

    @Query("SELECT COUNT(b) FROM Bien b WHERE b.subCategoria.id = :subcategoriaId")
    long contarPorSubcategoria(@Param("subcategoriaId") Long subcategoriaId);
}
