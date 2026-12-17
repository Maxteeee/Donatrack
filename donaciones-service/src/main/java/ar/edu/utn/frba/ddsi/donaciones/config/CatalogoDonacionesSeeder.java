package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import jakarta.persistence.EntityManager;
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
public class CatalogoDonacionesSeeder implements CommandLineRunner {

    private final EntityManager entityManager;

    @Override
    @Transactional
    public void run(String... args) {
        cargar("Alimentos", "Arroz", TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);
        cargar("Higiene", "Jabón", TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        log.debug("Catálogo de Donaciones disponible: categorías y subcategorías.");
    }

    private void cargar(
            String nombreCategoria,
            String nombreSubcategoria,
            TipoBien tipoBien,
            UnidadMedida unidad) {
        Categoria categoria =
                entityManager
                        .createQuery(
                                "SELECT c FROM Categoria c WHERE c.nombre = :nombre",
                                Categoria.class)
                        .setParameter("nombre", nombreCategoria)
                        .getResultStream()
                        .findFirst()
                        .orElseGet(
                                () -> {
                                    Categoria nueva = new Categoria(nombreCategoria);
                                    entityManager.persist(nueva);
                                    return nueva;
                                });

        boolean existeSubcategoria =
                !entityManager
                        .createQuery(
                                "SELECT s.id FROM SubCategoria s WHERE s.categoria = :categoria AND s.nombre = :nombre",
                                Long.class)
                        .setParameter("categoria", categoria)
                        .setParameter("nombre", nombreSubcategoria)
                        .setMaxResults(1)
                        .getResultList()
                        .isEmpty();
        if (!existeSubcategoria) {
            entityManager.persist(
                    new SubCategoria(nombreSubcategoria, categoria, tipoBien, unidad));
        }
    }
}
