package ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {
    Optional<Notificacion> findByEventId(String eventId);

    List<Notificacion> findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
            TipoDestinatario destinatarioTipo, Long destinatarioId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            """
            update Notificacion n set n.leida = true
            where n.leida = false and n.destinatarioTipo = :tipo and n.destinatarioId = :destinatarioId
            """)
    int marcarTodasComoLeidas(
            @Param("tipo") TipoDestinatario tipo, @Param("destinatarioId") Long destinatarioId);
}
