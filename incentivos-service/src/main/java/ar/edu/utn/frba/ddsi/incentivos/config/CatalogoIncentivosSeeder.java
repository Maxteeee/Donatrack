package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Completitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.HabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Racha;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
        name = "app.seed.catalog.enabled",
        havingValue = "true",
        matchIfMissing = true)
@RequiredArgsConstructor
@Slf4j
public class CatalogoIncentivosSeeder implements CommandLineRunner {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public void run(String... args) {
        Long categorias =
                entityManager
                        .createQuery("SELECT COUNT(c) FROM Categoria c", Long.class)
                        .getSingleResult();
        if (categorias > 0) {
            log.debug("Catálogo de Incentivos omitido: ya existen categorías.");
            return;
        }

        Mision variedad =
                new Mision(
                        "Variedad",
                        "Doná bienes de al menos dos categorías distintas.",
                        2,
                        new Insignia(null, "Medalla Completitud"),
                        new Completitud(2));
        Mision volumen =
                new Mision(
                        "Gran volumen",
                        "Aportá diez o más bienes en una donación segmentada.",
                        10,
                        new Insignia(null, "Medalla Hábil Donador"),
                        new HabilDonador(10));
        Mision impacto =
                new Mision(
                        "Impacto real",
                        "Lográ que dos donaciones sean entregadas y confirmadas.",
                        2,
                        new Insignia(null, "Medalla Impacto Real"),
                        new DonacionesExitosas(2));
        Mision constancia =
                new Mision(
                        "Constancia",
                        "Doná durante dos meses consecutivos.",
                        2,
                        new Insignia(null, "Medalla Hábito Solidario"),
                        new Racha());

        // PerfilService toma la categoría de menor ID como nivel inicial.
        Categoria colaborador =
                new Categoria("Colaborador", null, new ArrayList<>(List.of(variedad)));
        Categoria sostenedor = new Categoria("Sostenedor", null, new ArrayList<>(List.of(volumen)));
        Categoria transformador =
                new Categoria("Transformador", null, new ArrayList<>(List.of(impacto, constancia)));
        entityManager.persist(colaborador);
        entityManager.persist(sostenedor);
        entityManager.persist(transformador);
        colaborador.setSiguienteCategoria(sostenedor);
        sostenedor.setSiguienteCategoria(transformador);
        log.debug("Catálogo de Incentivos disponible: 3 categorías, 4 misiones y 4 insignias.");
    }
}
