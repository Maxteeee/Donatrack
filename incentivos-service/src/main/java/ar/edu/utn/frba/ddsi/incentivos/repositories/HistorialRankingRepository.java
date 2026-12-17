package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.RankingMensual;
import java.time.YearMonth;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface HistorialRankingRepository extends JpaRepository<RankingMensual, YearMonth> {
    Optional<RankingMensual> findByPeriodo(YearMonth periodo);
}
