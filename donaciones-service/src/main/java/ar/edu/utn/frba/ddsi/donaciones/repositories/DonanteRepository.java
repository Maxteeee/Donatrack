package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DonanteRepository extends JpaRepository<Donante, Long> {

    @Query(
            value =
                    "SELECT tipo_documento, documento FROM donante WHERE REGEXP_REPLACE(documento, '[^0-9A-Za-z]', '') IN (:documentos)",
            nativeQuery = true)
    List<Object[]> documentosDelLote(@Param("documentos") java.util.Collection<String> documentos);

    default Optional<Donante> buscarPorId(Long id) {
        return findById(id);
    }

    default Donante guardar(Donante donante) {
        return save(donante);
    }

    @Query(
            "SELECT d FROM Donante d WHERE d.ultimaInteraccion IS NOT NULL AND d.ultimaInteraccion < :fecha")
    List<Donante> buscarDonantesInactivosDesde(@Param("fecha") LocalDate fecha);

    @Query(
            "SELECT d FROM Donante d"
                    + " WHERE d.id IN (SELECT h.id FROM DonanteHumano h WHERE h.usuarioAuthId = :usuarioAuthId)"
                    + " OR d.id IN (SELECT j.id FROM DonanteJuridico j JOIN j.representantes r"
                    + " WHERE r.usuarioAuthId = :usuarioAuthId)")
    List<Donante> buscarPorUsuarioAuthId(@Param("usuarioAuthId") Long usuarioAuthId);

    @Query(
            "SELECT d FROM Donante d WHERE d.documento LIKE CONCAT('%', :texto, '%')"
                    + " OR d.id IN (SELECT h.id FROM DonanteHumano h"
                    + " WHERE LOWER(CONCAT(h.nombre, ' ', h.apellido)) LIKE LOWER(CONCAT('%', :texto, '%')))"
                    + " OR d.id IN (SELECT j.id FROM DonanteJuridico j"
                    + " WHERE LOWER(j.razonSocial) LIKE LOWER(CONCAT('%', :texto, '%')))")
    List<Donante> buscarPorTexto(@Param("texto") String texto, Pageable pageable);

    default void eliminar(Long id) {
        deleteById(id);
    }
}
