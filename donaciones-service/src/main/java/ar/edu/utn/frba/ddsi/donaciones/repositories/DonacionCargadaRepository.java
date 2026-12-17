package ar.edu.utn.frba.ddsi.donaciones.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DonacionCargadaRepository extends JpaRepository<DonacionCargada, Long> {

    default Optional<DonacionCargada> buscarPorId(Long id) {
        return findById(id);
    }

    default DonacionCargada guardar(DonacionCargada donacion) {
        return save(donacion);
    }
}
