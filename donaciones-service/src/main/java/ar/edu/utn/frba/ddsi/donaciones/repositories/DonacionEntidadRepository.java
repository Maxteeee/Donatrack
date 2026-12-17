package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository.EventoSeguimiento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** Consultas de donaciones segmentadas vistas desde la entidad beneficiaria que las recibe. */
public interface DonacionEntidadRepository extends Repository<DonacionSegmentada, Long> {

    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.subCategoria s
            join fetch s.categoria
            join fetch d.donante
            join fetch d.donacionOrigen
            where d.entidadAsignada.id = :entidadId
            order by d.fecha desc, d.id desc
            """)
    List<DonacionSegmentada> buscarPorEntidad(@Param("entidadId") Long entidadId);

    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.subCategoria
            join fetch d.entidadAsignada
            where d.entidadAsignada.id = :entidadId and d.estadoActual = :estado
            order by d.id
            """)
    List<DonacionSegmentada> buscarPorEntidadYEstado(
            @Param("entidadId") Long entidadId, @Param("estado") EstadoDonacion estado);

    @Query(
            """
            select c.id as id, d.id as donacionSegmentadaId, c.fecha as fecha,
                   c.estadoNuevo as estadoNuevo, c.motivo as motivo
            from DonacionSegmentada d join d.historial c
            where d.entidadAsignada.id = :entidadId
              and ((c.estadoAnterior = 'ListaParaEntregar' and c.estadoNuevo = 'EnTraslado')
                or (c.estadoAnterior = 'EnTraslado' and c.estadoNuevo in ('Entregada', 'EntregaFallida')))
              and (:fechaAntes is null or c.fecha < :fechaAntes
                or (c.fecha = :fechaAntes and c.id < :idAntes))
            order by c.fecha desc, c.id desc
            """)
    List<EventoSeguimiento> buscarEventosSeguimiento(
            @Param("entidadId") Long entidadId,
            @Param("fechaAntes") LocalDateTime fechaAntes,
            @Param("idAntes") Long idAntes,
            Pageable pageable);
}
