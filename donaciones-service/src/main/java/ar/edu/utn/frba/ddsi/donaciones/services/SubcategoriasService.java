package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Subcategorias.SubcategoriasMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.ActualizarSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.CrearSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.SubcategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriasRepository;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SubcategoriasService {

    private SubcategoriasRepository subcategoriasRepository;
    private SubcategoriasMapper subcategoriasMapper;
    private CategoriasRepository categoriasRepository;
    private BienRepository bienRepository;

    public SubcategoriasService(
            SubcategoriasRepository subcategoriasRepository,
            SubcategoriasMapper subcategoriasMapper,
            CategoriasRepository categoriasRepository,
            BienRepository bienRepository) {
        this.subcategoriasRepository = subcategoriasRepository;
        this.categoriasRepository = categoriasRepository;
        this.subcategoriasMapper = subcategoriasMapper;
        this.bienRepository = bienRepository;
    }

    public SubcategoriaResponseDTO crear(CrearSubcategoriaRequestDTO request) {

        Categoria categoria = buscarCategoria(request.categoriaId());
        String nombre = sinEspaciosSobrantes(request.nombre());
        validarNombreDisponible(nombre, categoria.getId(), null);
        SubCategoria subCategoria =
                new SubCategoria(nombre, categoria, request.tipo(), request.unidad());

        SubCategoria guardada = subcategoriasRepository.guardar(subCategoria);
        LogNegocio.info(
                log,
                "Subcategoría creada: subcategoriaId={}, categoriaId={}",
                guardada.getId(),
                categoria.getId());

        return subcategoriasMapper.toDTO(guardada);
    }

    public SubcategoriaResponseDTO actualizar(Long id, ActualizarSubcategoriaRequestDTO request) {

        SubCategoria subCategoria = buscarPorId(id);
        Long categoriaId = subCategoria.getCategoria().getId();
        String nombre = sinEspaciosSobrantes(request.nombre());

        validarNombreDisponible(nombre, categoriaId, id);
        validarCambioDeTipo(subCategoria, request.tipo());

        subCategoria.cambiarAtributos(nombre, request.tipo(), request.unidad());

        return subcategoriasMapper.toDTO(subcategoriasRepository.guardar(subCategoria));
    }

    public Page<SubcategoriaResponseDTO> obtenerTodas(
            String nombre, Long categoriaId, Pageable pageable) {
        return subcategoriasRepository
                .buscar(nombre, categoriaId, pageable)
                .map(subcategoriasMapper::toDTO);
    }

    public SubcategoriaResponseDTO obtenerPorId(Long id) {

        SubCategoria subcategoria = this.buscarPorId(id);

        return subcategoriasMapper.toDTO(subcategoria);
    }

    // METODOS

    /**
     * Dos subcategorías con el mismo nombre dentro de la misma categoría se muestran
     * indistinguibles en el select de registro de donaciones, así que el nombre es único dentro de
     * su categoría.
     *
     * @param idEditada id de la subcategoría que se está renombrando, o null en un alta
     */
    private void validarNombreDisponible(String nombre, Long categoriaId, Long idEditada) {
        boolean yaExiste =
                idEditada == null
                        ? subcategoriasRepository.existsByNombreIgnoreCaseAndCategoria_Id(
                                nombre, categoriaId)
                        : subcategoriasRepository.existsByNombreIgnoreCaseAndCategoria_IdAndIdNot(
                                nombre, categoriaId, idEditada);
        if (yaExiste) {
            throw new BusinessRuleException(
                    "Ya existe una subcategoría con el nombre \"" + nombre + "\" en esa categoría");
        }
    }

    /**
     * El nombre se guarda ya sin espacios sobrantes, igual que en el servicio de categorías, para
     * que el select de registro de donaciones no muestre dos opciones que el admin no puede
     * distinguir.
     */
    private static String sinEspaciosSobrantes(String nombre) {
        return nombre == null ? null : nombre.trim();
    }

    /**
     * El tipo de bien define qué datos se exigen al cargar un bien de esta subcategoría: los
     * perecederos piden fecha de vencimiento y los que tienen estado piden si están usados. Esa
     * regla solo se chequea al crear el bien, así que cambiar el tipo de una subcategoría que ya
     * tiene bienes cargados dejaría esos bienes con datos que ya no corresponden. Nombre y unidad
     * de medida sí se pueden cambiar siempre.
     */
    private void validarCambioDeTipo(SubCategoria subCategoria, TipoBien tipoNuevo) {
        if (tipoNuevo == subCategoria.getTipoBien()) {
            return;
        }
        if (bienRepository.contarPorSubcategoria(subCategoria.getId()) > 0) {
            throw new BusinessRuleException(
                    "No se puede cambiar el tipo de bien de \""
                            + subCategoria.getNombre()
                            + "\" porque ya tiene bienes cargados. Podés cambiar el nombre y la unidad.");
        }
    }

    private SubCategoria buscarPorId(Long id) {
        Optional<SubCategoria> subcategoria = this.subcategoriasRepository.buscarPorId(id);
        return subcategoria.orElseThrow(() -> new NotFoundException("Subcategoria no encontrada"));
    }

    private Categoria buscarCategoria(Long id) {
        return categoriasRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Categoria no encontrada"));
    }
}
