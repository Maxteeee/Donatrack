package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EstadoDonacion;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DonacionSegmentadaRepository extends JpaRepository<DonacionSegmentada, Long> {

    @Query(
            "select distinct d from DonacionSegmentada d join fetch d.subCategoria left join fetch d.bienes where d.id in :ids")
    List<DonacionSegmentada> buscarParaMapa(@Param("ids") Collection<Long> ids);

    List<DonacionSegmentada> findByDonanteIdOrderByFechaDescIdDesc(Long donanteId);

    @Query(
            "select d from DonacionSegmentada d join fetch d.donante where d.id in :ids order by d.id")
    List<DonacionSegmentada> buscarConDonantePorIds(@Param("ids") Collection<Long> ids);

    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.donante donante
            left join fetch treat(donante as DonanteHumano).direccion
            left join fetch treat(donante as DonanteJuridico).direccion
            where d.id in :ids
            """)
    List<DonacionSegmentada> buscarConDonanteParaGestionPorIds(@Param("ids") Collection<Long> ids);

    @Query(
            """
            select d.id as id, sum(b.cantidad) as total,
                   count(b.id) as bienes, count(b.cantidad) as cantidades,
                   min(b.fechaVencimiento) as fechaVencimiento
            from DonacionSegmentada d left join d.bienes b
            where d.id in :ids
            group by d.id
            """)
    List<ResumenBienesGestion> resumirBienesParaGestion(@Param("ids") Collection<Long> ids);

    interface ResumenBienesGestion {
        Long getId();

        Double getTotal();

        Long getBienes();

        Long getCantidades();

        LocalDate getFechaVencimiento();
    }

    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.subCategoria
            left join fetch d.entidadAsignada
            where d.donante.id = :donanteId and d.estadoActual = :estado
            order by d.id
            """)
    List<DonacionSegmentada> buscarParaSeguimiento(
            @Param("donanteId") Long donanteId, @Param("estado") EstadoDonacion estado);

    @Query(
            """
            select c.id as id, d.id as donacionSegmentadaId, c.fecha as fecha,
                   c.estadoNuevo as estadoNuevo, c.motivo as motivo
            from DonacionSegmentada d join d.historial c
            where d.donante.id = :donanteId
              and ((c.estadoAnterior = 'ListaParaEntregar' and c.estadoNuevo = 'EnTraslado')
                or (c.estadoAnterior = 'EnTraslado' and c.estadoNuevo in ('Entregada', 'EntregaFallida')))
              and (:fechaAntes is null or c.fecha < :fechaAntes
                or (c.fecha = :fechaAntes and c.id < :idAntes))
            order by c.fecha desc, c.id desc
            """)
    List<EventoSeguimiento> buscarEventosSeguimiento(
            @Param("donanteId") Long donanteId,
            @Param("fechaAntes") LocalDateTime fechaAntes,
            @Param("idAntes") Long idAntes,
            Pageable pageable);

    interface EventoSeguimiento {
        Long getId();

        Long getDonacionSegmentadaId();

        LocalDateTime getFecha();

        String getEstadoNuevo();

        String getMotivo();
    }

    // La comparación binaria conserva la igualdad exacta del convertidor bajo la colación de MySQL.
    @Query(
            """
            select d.id as id, d.estadoActual as estadoActual, d.fecha as fechaRegistro,
                   d.esDestacada as destacada, s.nombre as articulo, s.unidadMedida as unidadMedida,
                   e.id as entidadId, e.razonSocial as entidadRazonSocial
            from DonacionSegmentada d
            join d.subCategoria s
            left join d.entidadAsignada e
            where d.id > :despuesDe
              and cast(d.estadoActual as Binary) in :codigosEstado
              and (:entidadId is null or e.id = :entidadId)
              and (:desde is null or d.fecha >= :desde)
              and (:hasta is null or d.fecha <= :hasta)
              and (:vencimiento is null or :vencimiento = (
                    select min(b.fechaVencimiento) from d.bienes b
                  ))
            order by d.id asc
            """)
    List<FilaGestion> buscarPaginaParaGestion(
            @Param("despuesDe") long despuesDe,
            @Param("codigosEstado") List<byte[]> codigosEstado,
            @Param("entidadId") Long entidadId,
            @Param("desde") LocalDate desde,
            @Param("hasta") LocalDate hasta,
            @Param("vencimiento") LocalDate vencimiento,
            Pageable pageable);

    interface FilaGestion {
        Long getId();

        EstadoDonacion getEstadoActual();

        LocalDate getFechaRegistro();

        boolean getDestacada();

        String getArticulo();

        UnidadMedida getUnidadMedida();

        Long getEntidadId();

        String getEntidadRazonSocial();
    }

    // El converter de EstadoDonacion persiste Entregada como ENTREGADA.
    @Query(
            value =
                    """
            SELECT entidad_beneficiaria_id AS entidadId, COUNT(*) AS total
            FROM donacion_segmentada
            WHERE estado = 'ENTREGADA' AND entidad_beneficiaria_id IN (:entidadIds)
            GROUP BY entidad_beneficiaria_id
            """,
            nativeQuery = true)
    List<TotalEntregadoPorEntidad> contarEntregadasPorEntidades(
            @Param("entidadIds") List<Long> entidadIds);

    interface TotalEntregadoPorEntidad {
        Long getEntidadId();

        long getTotal();
    }

    default Optional<DonacionSegmentada> buscarPorId(Long id) {
        return findById(id);
    }

    default DonacionSegmentada guardar(DonacionSegmentada donacion) {
        return save(donacion);
    }

    default List<DonacionSegmentada> buscarTodas() {
        return findAll();
    }

    default long contarTodas() {
        return count();
    }

    // Para la landing pública: solo donaciones ya asignadas a una entidad, de la más reciente a la
    // más antigua. Los fetch joins son todos a-one, así que el Pageable se aplica en la consulta.
    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.subCategoria s
            join fetch s.categoria
            join fetch d.donacionOrigen
            join fetch d.entidadAsignada
            where d.entidadAsignada is not null
            order by d.fecha desc, d.id desc
            """)
    List<DonacionSegmentada> buscarRecientes(Pageable pageable);

    @Query(
            """
            select d from DonacionSegmentada d
            join fetch d.subCategoria s
            join fetch s.categoria
            join fetch d.donacionOrigen
            join fetch d.entidadAsignada
            where d.esDestacada = true and d.estadoActual = :estado
              and d.fecha between :desde and :hasta
            order by d.fecha desc, d.id desc
            """)
    List<DonacionSegmentada> buscarDestacadas(
            @Param("desde") java.time.LocalDate desde,
            @Param("hasta") java.time.LocalDate hasta,
            @Param("estado") EstadoDonacion estado,
            Pageable pageable);
}
