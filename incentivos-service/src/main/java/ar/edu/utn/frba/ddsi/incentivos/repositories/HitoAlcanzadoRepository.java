package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.HitoAlcanzado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HitoAlcanzadoRepository extends JpaRepository<HitoAlcanzado, Long> {
    List<HitoAlcanzado> findByFueDifundidoFalse();
}
