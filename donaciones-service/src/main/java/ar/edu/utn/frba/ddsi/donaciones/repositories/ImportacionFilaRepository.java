package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ImportacionFilaRepository extends JpaRepository<ImportacionFila, UUID> {
    @Query(
            "select distinct f.lote from ImportacionFila f where f.importacionId = :id and f.estado = 'PENDIENTE' and f.proximoIntento <= :ahora and f.lote not in :ocupados order by f.lote")
    List<Long> buscarLotesDisponibles(
            @Param("id") UUID id,
            @Param("ahora") Instant ahora,
            @Param("ocupados") Collection<Long> ocupados,
            Pageable pagina);

    @Query(
            "select f from ImportacionFila f where f.importacionId = :id and f.lote = :lote and f.estado = 'PENDIENTE' and f.proximoIntento <= :ahora order by f.numeroRegistro")
    List<ImportacionFila> buscarDisponiblesDelLote(
            @Param("id") UUID id,
            @Param("lote") long lote,
            @Param("ahora") Instant ahora,
            Pageable pagina);

    @Query(
            "select f.estado, count(f) from ImportacionFila f where f.importacionId = :id group by f.estado")
    List<Object[]> contarEstados(@Param("id") UUID id);
}
