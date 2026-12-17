package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.ImportacionResumen;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.Importacion;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ImportacionRepository extends JpaRepository<Importacion, UUID> {
    Optional<ImportacionResumen> findResumenById(UUID id);

    /** Se invoca primero dentro de cada transacción de escritura; no selecciona el BLOB. */
    @Query(value = "select id from importaciones where id = :id for update", nativeQuery = true)
    Object bloquear(@Param("id") UUID id);

    Page<ImportacionResumen> findAllResumenBy(Pageable pagina);

    @Query("select i.contenido from Importacion i where i.id = :id")
    byte[] contenido(@Param("id") UUID id);

    @Modifying
    @Query(
            "update Importacion i set i.ultimoRegistro = :ultimo, i.lecturaTerminada = :fin, i.estado = 'EN_PROCESO' where i.id = :id")
    void avanzar(@Param("id") UUID id, @Param("ultimo") long ultimo, @Param("fin") boolean fin);

    @Modifying
    @Query(
            "update Importacion i set i.completos = :completos, i.errores = :errores, i.duplicados = :duplicados, i.pendientes = :pendientes, i.estado = :estado, i.finalizadaEn = :fecha where i.id = :id")
    void resumen(
            @Param("id") UUID id,
            @Param("completos") long completos,
            @Param("errores") long errores,
            @Param("duplicados") long duplicados,
            @Param("pendientes") long pendientes,
            @Param("estado") String estado,
            @Param("fecha") Instant fecha);

    @Modifying
    @Query(
            "update Importacion i set i.estado = 'FALLIDA', i.errorGeneral = 'No se pudo leer el archivo CSV. Revisá su formato y encabezados.', i.finalizadaEn = :fecha where i.id = :id and i.estado <> 'FALLIDA'")
    void fallar(@Param("id") UUID id, @Param("fecha") Instant fecha);

    @Query(
            "select i.id from Importacion i where i.estado in ('PENDIENTE', 'EN_PROCESO') order by i.creadaEn, i.id")
    List<UUID> buscarActivas();
}
