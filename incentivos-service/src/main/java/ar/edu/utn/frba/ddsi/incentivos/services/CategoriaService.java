package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.CategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.CategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.InsigniaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.repositories.CategoriaRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.MisionRepository;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final MisionRepository misionRepository;

    public CategoriaService(
            CategoriaRepository categoriaRepository, MisionRepository misionRepository) {
        this.categoriaRepository = categoriaRepository;
        this.misionRepository = misionRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponseDTO> obtenerTodasLasCategorias() {
        return categoriaRepository.findAll().stream().map(this::mapearACategoriaResponse).toList();
    }

    @Transactional
    public CategoriaResponseDTO crearCategoria(CategoriaRequestDTO dto) {

        Categoria siguienteCategoria = null;
        if (dto.siguienteCategoriaId() != null) {
            siguienteCategoria =
                    categoriaRepository
                            .findById(dto.siguienteCategoriaId())
                            .orElseThrow(
                                    () ->
                                            new RuntimeException(
                                                    "No se encontró la categoría siguiente con ID: "
                                                            + dto.siguienteCategoriaId()));
        }

        List<Mision> misionesAsignadas =
                dto.misionesIds().stream()
                        .map(
                                id ->
                                        misionRepository
                                                .findById(id)
                                                .orElseThrow(
                                                        () ->
                                                                new RuntimeException(
                                                                        "No se encontró la misión con ID: "
                                                                                + id)))
                        .toList();

        Categoria nuevaCategoria =
                new Categoria(dto.nombre(), siguienteCategoria, misionesAsignadas);

        Categoria guardada = categoriaRepository.save(nuevaCategoria);
        LogNegocio.info(log, "Categoría de incentivos creada: categoriaId={}", guardada.getId());
        return mapearACategoriaResponse(guardada);
    }

    public CategoriaResponseDTO obtenerCategoriaPorId(Long id) {
        Categoria categoria =
                categoriaRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));
        return mapearACategoriaResponse(categoria);
    }

    @Transactional
    public CategoriaResponseDTO actualizarCategoria(Long id, CategoriaRequestDTO dto) {
        Categoria existente =
                categoriaRepository
                        .findById(id)
                        .orElseThrow(() -> new RuntimeException("Categoría no encontrada"));

        Categoria siguienteCategoria = null;
        if (dto.siguienteCategoriaId() != null) {
            siguienteCategoria =
                    categoriaRepository
                            .findById(dto.siguienteCategoriaId())
                            .orElseThrow(
                                    () ->
                                            new RuntimeException(
                                                    "Categoría siguiente no encontrada"));
        }

        List<Mision> misionesAsignadas =
                dto.misionesIds().stream()
                        .map(
                                misionId ->
                                        misionRepository
                                                .findById(misionId)
                                                .orElseThrow(
                                                        () ->
                                                                new RuntimeException(
                                                                        "Misión no encontrada con ID: "
                                                                                + misionId)))
                        .toList();

        existente.setNombre(dto.nombre());
        existente.setSiguienteCategoria(siguienteCategoria);
        existente.actualizarMisiones(misionesAsignadas);

        return mapearACategoriaResponse(categoriaRepository.save(existente));
    }

    @Transactional
    public void eliminarCategoria(Long id) {
        categoriaRepository.deleteById(id);
    }

    public Categoria obtenerPrimerCategoria() {
        return categoriaRepository
                .findFirstByOrderByIdAsc()
                .orElseThrow(
                        () -> new RuntimeException("No se encontró la categoría base en la BD"));
    }

    private CategoriaResponseDTO mapearACategoriaResponse(Categoria categoria) {
        Long siguienteId =
                (categoria.getSiguienteCategoria() != null)
                        ? categoria.getSiguienteCategoria().getId()
                        : null;

        List<MisionResponseDTO> misionesDTO =
                categoria.getMisiones().stream().map(this::mapearAMisionResponse).toList();

        return new CategoriaResponseDTO(
                categoria.getId(), categoria.getNombre(), siguienteId, misionesDTO);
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
}
