package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Categorias.CategoriasMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.ActualizarCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CrearCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriasRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CategoriasService {

    private final CategoriasRepository categoriasRepository;
    private final CategoriasMapper categoriasMapper;

    public CategoriasService(
            CategoriasRepository categoriasRepository, CategoriasMapper categoriasMapper) {
        this.categoriasRepository = categoriasRepository;
        this.categoriasMapper = categoriasMapper;
    }

    public CategoriaResponseDTO crear(CrearCategoriaRequestDTO request) {
        String nombre = sinEspaciosSobrantes(request.nombre());
        validarNombreDisponible(nombre, null);
        Categoria categoria = new Categoria(nombre);
        Categoria guardada = categoriasRepository.guardar(categoria);
        LogNegocio.info(log, "Categoría creada: categoriaId={}", guardada.getId());
        return categoriasMapper.toDTO(guardada);
    }

    public CategoriaResponseDTO actualizar(Long id, ActualizarCategoriaRequestDTO request) {
        Categoria categoria = buscarPorId(id);
        String nombre = sinEspaciosSobrantes(request.nombre());
        validarNombreDisponible(nombre, id);
        categoria.renombrar(nombre);
        return categoriasMapper.toDTO(categoriasRepository.guardar(categoria));
    }

    /**
     * El catálogo se muestra en un select agrupado por categoría, así que dos categorías con el
     * mismo nombre producen una pantalla ambigua y hacen que los filtros por categoría devuelvan
     * duplicados. Se rechaza el alta y el renombrado que choquen con otra categoría.
     *
     * @param idEditada id de la categoría que se está renombrando, o null en un alta
     */
    private void validarNombreDisponible(String nombre, Long idEditada) {
        boolean yaExiste =
                idEditada == null
                        ? categoriasRepository.existsByNombreIgnoreCase(nombre)
                        : categoriasRepository.existsByNombreIgnoreCaseAndIdNot(nombre, idEditada);
        if (yaExiste) {
            throw new BusinessRuleException(
                    "Ya existe una categoría con el nombre \"" + nombre + "\"");
        }
    }

    /**
     * El nombre se guarda ya sin espacios sobrantes para que " Higiene " y "Higiene" no se cuelen
     * como dos categorías distintas en el select. La comparación en sí la resuelve la consulta, que
     * ignora mayúsculas; acá solo se acota lo que se persiste.
     */
    private static String sinEspaciosSobrantes(String nombre) {
        return nombre == null ? null : nombre.trim();
    }

    public Page<CategoriaResponseDTO> obtenerTodas(String nombre, Pageable pageable) {
        return categoriasRepository.buscar(nombre, pageable).map(categoriasMapper::toDTO);
    }

    public CategoriaResponseDTO obtenerPorId(Long id) {
        return categoriasMapper.toDTO(buscarPorId(id));
    }

    public Categoria buscarPorId(Long id) {
        return categoriasRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("Categoria no encontrada"));
    }
}
