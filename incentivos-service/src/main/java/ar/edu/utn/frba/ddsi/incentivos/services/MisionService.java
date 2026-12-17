package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.MisionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.InsigniaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.*;
import ar.edu.utn.frba.ddsi.incentivos.repositories.InsigniaRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.MisionRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MisionService {

    private final MisionRepository misionRepository;
    private final InsigniaRepository insigniaRepository;

    public MisionService(MisionRepository misionRepository, InsigniaRepository insigniaRepository) {
        this.misionRepository = misionRepository;
        this.insigniaRepository = insigniaRepository;
    }

    public List<MisionResponseDTO> obtenerTodasLasMisiones() {
        return misionRepository.findAll().stream().map(this::mapearAMisionResponse).toList();
    }

    @Transactional
    public MisionResponseDTO crearMision(MisionRequestDTO dto) {

        Insignia insignia =
                insigniaRepository
                        .findById(dto.insigniaId())
                        .orElseThrow(
                                () ->
                                        new RuntimeException(
                                                "No se encontró la insignia con ID: "
                                                        + dto.insigniaId()));

        CriterioDeEvaluacion criterio =
                instanciarCriterio(dto.tipoCriterio(), dto.cantidadObjetivo());

        Mision nuevaMision =
                new Mision(
                        dto.nombre(),
                        dto.descripcion(),
                        dto.cantidadObjetivo(),
                        insignia,
                        criterio);

        Mision guardada = misionRepository.save(nuevaMision);
        return mapearAMisionResponse(guardada);
    }

    public MisionResponseDTO obtenerMisionPorId(Long id) {
        Mision mision =
                misionRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Misión no encontrada"));
        return mapearAMisionResponse(mision);
    }

    @Transactional
    public MisionResponseDTO actualizarMision(Long id, MisionRequestDTO dto) {
        Mision existente =
                misionRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Misión no encontrada"));

        Insignia insignia =
                insigniaRepository
                        .findById(dto.insigniaId())
                        .orElseThrow(() -> new RuntimeException("Insignia no encontrada"));

        existente.setNombre(dto.nombre());
        existente.setCantidadObjetivo(dto.cantidadObjetivo());
        existente.setInsignia(insignia);
        existente.setCriterio(instanciarCriterio(dto.tipoCriterio(), dto.cantidadObjetivo()));

        return mapearAMisionResponse(misionRepository.save(existente));
    }

    @Transactional
    public void eliminarMision(Long id) {
        misionRepository.deleteById(id);
    }

    private MisionResponseDTO mapearAMisionResponse(Mision mision) {
        String tipoCriterio = mision.getCriterio().getClass().getSimpleName();
        return new MisionResponseDTO(
                mision.getId(),
                mision.getNombre(),
                mision.getDescripcion(),
                mision.getCantidadObjetivo(),
                mapearAInsigniaResponse(mision.getInsignia()),
                tipoCriterio);
    }

    private InsigniaResponseDTO mapearAInsigniaResponse(Insignia insignia) {
        return new InsigniaResponseDTO(
                insignia.getId(), insignia.getImagen(), insignia.getTextoDescriptivo());
    }

    private CriterioDeEvaluacion instanciarCriterio(String tipo, Integer objetivo) {
        return switch (tipo.toUpperCase()) {
            case "DONACIONES_EXITOSAS" -> new DonacionesExitosas(objetivo);
            case "RACHA" -> new Racha();
            case "COMPLETITUD" -> new Completitud(objetivo);
            case "HABIL_DONADOR" -> new HabilDonador(objetivo);

            default -> throw new IllegalArgumentException("Tipo de criterio desconocido: " + tipo);
        };
    }
}
