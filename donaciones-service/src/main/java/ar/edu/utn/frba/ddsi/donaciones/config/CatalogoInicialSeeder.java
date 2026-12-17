package ar.edu.utn.frba.ddsi.donaciones.config;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriasRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CatalogoInicialSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogoInicialSeeder.class);

    private final CategoriasRepository categoriasRepository;
    private final SubcategoriasRepository subcategoriasRepository;

    public CatalogoInicialSeeder(
            CategoriasRepository categoriasRepository,
            SubcategoriasRepository subcategoriasRepository) {
        this.categoriasRepository = categoriasRepository;
        this.subcategoriasRepository = subcategoriasRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (categoriasRepository.count() > 0) {
            log.debug("Catálogo de categorías ya cargado, se omite el seed.");
            return;
        }

        Categoria alimentos = categoriasRepository.guardar(new Categoria("Alimentos"));
        Categoria ropa = categoriasRepository.guardar(new Categoria("Ropa"));
        Categoria educacion = categoriasRepository.guardar(new Categoria("Educación"));

        subcategoriasRepository.guardar(
                new SubCategoria("Arroz", alimentos, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS));
        subcategoriasRepository.guardar(
                new SubCategoria("Leche", alimentos, TipoBien.PERECEDERO, UnidadMedida.LITROS));
        subcategoriasRepository.guardar(
                new SubCategoria("Remeras", ropa, TipoBien.CON_ESTADO, UnidadMedida.UNIDADES));
        subcategoriasRepository.guardar(
                new SubCategoria(
                        "Útiles escolares", educacion, TipoBien.SIMPLE, UnidadMedida.UNIDADES));

        log.debug("Catálogo de donaciones cargado: 3 categorías y 4 subcategorías.");
    }
}
