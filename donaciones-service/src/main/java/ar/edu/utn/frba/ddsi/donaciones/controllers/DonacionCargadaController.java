package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.*;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionCargadaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@Tag(name = "Donaciones cargadas", description = "Endpoints para la gestion de donaciones cargadas")
@RequestMapping("/donaciones")
public class DonacionCargadaController {

    private final DonacionCargadaService donacionService;

    public DonacionCargadaController(DonacionCargadaService donacionService) {
        this.donacionService = donacionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CrearDonacionReponseDTO crear(
            @Valid @RequestBody CrearDonacionCargadaRequestDTO request) {
        return donacionService.crear(request);
    }

    @GetMapping("/{id}")
    public DonacionCargadaDetalleResponseDTO buscarPorId(@PathVariable @Positive Long id) {
        return donacionService.buscarPorId(id);
    }

    @PatchMapping("/{id}")
    public ActualizarDescripcionDonacionReponseDTO actualizar(
            @PathVariable @Positive Long id,
            @RequestBody @Valid ActualizarDescripcionDonacionRequestDTO request) {

        return donacionService.actualizar(id, request);
    }
}
