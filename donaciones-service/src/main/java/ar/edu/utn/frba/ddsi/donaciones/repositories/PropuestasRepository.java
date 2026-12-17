package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.PropuestaMatchmaking;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PropuestasRepository extends JpaRepository<PropuestaMatchmaking, Long> {

    List<PropuestaMatchmaking> findByEstado(EstadoPropuesta estadoPropuesta);

    default List<PropuestaMatchmaking> buscarPropuestas(EstadoPropuesta estadoPropuesta) {
        return findByEstado(estadoPropuesta);
    }

    default void guardarTodas(List<PropuestaMatchmaking> propuestasInvalidadas) {
        saveAll(propuestasInvalidadas);
    }

    default void guardar(PropuestaMatchmaking propuestaMatchmaking) {
        save(propuestaMatchmaking);
    }

    List<PropuestaMatchmaking> findAll();

    default List<PropuestaMatchmaking> buscarTodas() {
        return findAll();
    }

    Optional<PropuestaMatchmaking> findByDonacionSegmentadaId(Long donacionSegmentadaId);

    default Optional<PropuestaMatchmaking> buscarPorId(Long id) {
        return findByDonacionSegmentadaId(id);
    }
}
