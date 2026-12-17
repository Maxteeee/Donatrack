package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.ActualizarCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CrearCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.CategoriasService;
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
@Tag(name = "Categorias", description = "Endpoints para la gestion de Categorias")
@RequestMapping("/categorias")
public class CategoriasController {

    private final CategoriasService categoriasService;

    public CategoriasController(CategoriasService categoriasService) {
        this.categoriasService = categoriasService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponseDTO crear(@Valid @RequestBody CrearCategoriaRequestDTO request) {
        return categoriasService.crear(request);
    }

    /**
     * Renombra una categoría. No hay borrado: el catálogo solo crece, porque las categorías están
     * referenciadas por subcategorías que a su vez referencian donaciones ya registradas.
     */
    @PutMapping("/{id}")
    public CategoriaResponseDTO actualizar(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ActualizarCategoriaRequestDTO request) {
        return categoriasService.actualizar(id, request);
    }

    @GetMapping
    public Page<CategoriaResponseDTO> obtenerTodas(
            @RequestParam(required = false) String nombre,
            @PageableDefault(size = 10) Pageable pageable) {
        return categoriasService.obtenerTodas(nombre, pageable);
    }

    @GetMapping("/{id}")
    public CategoriaResponseDTO obtenerPorId(@PathVariable @Positive Long id) {
        return categoriasService.obtenerPorId(id);
    }
}
