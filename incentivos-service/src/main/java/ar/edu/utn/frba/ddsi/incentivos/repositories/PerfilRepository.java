package ar.edu.utn.frba.ddsi.incentivos.repositories;

import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesCompletadasRankingResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface PerfilRepository extends JpaRepository<Perfil, Long> {
    java.util.Optional<Perfil> findByImportacionClave(String clave);

    Optional<Perfil> findByDonanteId(Long donanteId);

    @Query(
            "SELECT new ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesCompletadasRankingResponseDTO("
                    + "p.id, p.nombre, COALESCE(m.cantidadMisiones, 0))"
                    + " FROM Perfil p LEFT JOIN p.metricasMensuales m ON m.periodo = :periodo"
                    + " ORDER BY COALESCE(m.cantidadMisiones, 0) DESC, p.id ASC")
    List<MisionesCompletadasRankingResponseDTO> topPorMisionesCompletadas(
            @Param("periodo") YearMonth periodo, Pageable pageable);
}
