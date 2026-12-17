package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.ActualizarSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.CrearSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.SubcategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.SubcategoriasService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/subcategorias")
@Tag(name = "Subcategorias", description = "Endpoints para la gestion de subcategorias")
public class SubcategoriasController {

    private final SubcategoriasService subcategoriasService;

    public SubcategoriasController(SubcategoriasService subcategoriasService) {
        this.subcategoriasService = subcategoriasService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SubcategoriaResponseDTO crear(@Valid @RequestBody CrearSubcategoriaRequestDTO request) {
        return subcategoriasService.crear(request);
    }

    /**
     * Actualiza nombre, tipo de bien y unidad de medida. La subcategoría no cambia de categoría:
     * moverla dejaría las necesidades de las entidades que la piden apuntando a otra clasificación.
     * No hay borrado, porque {@code Bien}, {@code Necesidad} y {@code DonacionSegmentada} la
     * referencian.
     */
    @PutMapping("/{id}")
    public SubcategoriaResponseDTO actualizar(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ActualizarSubcategoriaRequestDTO request) {
        return subcategoriasService.actualizar(id, request);
    }

    @GetMapping
    public Page<SubcategoriaResponseDTO> obtenerTodas(
            @RequestParam(required = false) String nombre,
            @Positive @RequestParam(required = false) Long categoriaId,
            @PageableDefault(size = 10) Pageable pageable) {
        return subcategoriasService.obtenerTodas(nombre, categoriaId, pageable);
    }

    @GetMapping("/{id}")
    public SubcategoriaResponseDTO obtenerPorId(@PathVariable @Positive Long id) {
        return subcategoriasService.obtenerPorId(id);
    }
}
