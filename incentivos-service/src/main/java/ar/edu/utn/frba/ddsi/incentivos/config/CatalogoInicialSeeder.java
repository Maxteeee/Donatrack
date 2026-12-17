package ar.edu.utn.frba.ddsi.incentivos.config;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Completitud;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.HabilDonador;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.Racha;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaRepository;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class CatalogoInicialSeeder implements ApplicationRunner {

    private final CategoriaRepository categoriaRepository;

    @Override
    @Transactional
    public void run(@NonNull ApplicationArguments args) {
        if (categoriaRepository.count() > 0) {
            log.debug("Catálogo de incentivos ya cargado, se omite el seed.");
            return;
        }

        Mision variedad =
                new Mision(
                        "Misión 1: Variedad",
                        "Doná bienes de al menos 2 categorías distintas en un mismo envío.",
                        2,
                        new Insignia("url/bronce.png", "Medalla Completitud"),
                        new Completitud(2));
        Mision granVolumen =
                new Mision(
                        "Misión 2: Gran Volumen",
                        "Aportá 10 o más bienes en una única donación.",
                        10,
                        new Insignia("url/plata.png", "Medalla Hábil Donador"),
                        new HabilDonador(10));
        Mision impactoReal =
                new Mision(
                        "Misión 3: Impacto Real",
                        "Lográ que 2 de tus donaciones sean recibidas y confirmadas por los comedores.",
                        2,
                        new Insignia("url/oro.png", "Medalla Impacto Real"),
                        new DonacionesExitosas(2));
        Mision constancia =
                new Mision(
                        "Misión 4: Constancia",
                        "Mantené tu compromiso realizando al menos una donación durante 2 meses consecutivos.",
                        2,
                        new Insignia("url/diamante.png", "Medalla Hábito Solidario"),
                        new Racha());

        Categoria colaborador =
                categoriaRepository.save(
                        new Categoria("Colaborador", null, new ArrayList<>(List.of(variedad))));
        Categoria sostenedor =
                categoriaRepository.save(
                        new Categoria("Sostenedor", null, new ArrayList<>(List.of(granVolumen))));
        Categoria transformador =
                categoriaRepository.save(
                        new Categoria(
                                "Transformador",
                                null,
                                new ArrayList<>(List.of(impactoReal, constancia))));

        colaborador.setSiguienteCategoria(sostenedor);
        sostenedor.setSiguienteCategoria(transformador);
        categoriaRepository.saveAll(List.of(colaborador, sostenedor));

        log.debug("Catálogo de incentivos cargado: 4 insignias, 4 misiones y 3 categorías.");
    }
}
