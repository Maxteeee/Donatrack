package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.ActualizarNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.CrearNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.NecesidadesResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadesService;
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
@RequestMapping("/necesidades")
@Tag(name = "Necesidades", description = "Endpoints para la gestion de necesidades")
public class NecesidadesController {

    private final NecesidadesService necesidadesService;

    public NecesidadesController(NecesidadesService necesidadesService) {
        this.necesidadesService = necesidadesService;
    }

    // Crear
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NecesidadesResponseDTO crear(@Valid @RequestBody CrearNecesidadRequestDTO requestDTO) {
        return necesidadesService.crear(requestDTO);
    }

    // Obtener
    @GetMapping
    public Page<NecesidadesResponseDTO> obtenerTodas(
            @RequestParam(required = false) TipoNecesidad tipo,
            @RequestParam(required = false) Long subcategoriaId,
            @PageableDefault(size = 10, sort = "fechaCreacion") Pageable pageable) {
        return necesidadesService.obtenerTodas(tipo, subcategoriaId, pageable);
    }

    @GetMapping("/{id}")
    public NecesidadesResponseDTO obtenerPorId(@PathVariable @Positive Long id) {
        return necesidadesService.obtenerPorId(id);
    }

    // Borrar
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPorId(@PathVariable @Positive Long id) {
        necesidadesService.eliminarPorId(id);
    }

    // Cambiar
    @PatchMapping("/{id}")
    public NecesidadesResponseDTO actualizar(
            @PathVariable @Positive Long id,
            @Valid @RequestBody ActualizarNecesidadRequestDTO request) {
        return necesidadesService.actualizar(id, request);
    }
}
