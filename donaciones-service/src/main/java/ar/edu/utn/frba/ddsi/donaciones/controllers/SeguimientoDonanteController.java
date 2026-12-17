package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.*;
import ar.edu.utn.frba.ddsi.donaciones.services.SeguimientoDonanteService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequestMapping("/donantes/{id}/seguimiento")
public class SeguimientoDonanteController {
    private final SeguimientoDonanteService service;

    public SeguimientoDonanteController(SeguimientoDonanteService service) {
        this.service = service;
    }

    @GetMapping
    public List<SeguimientoSegmentoDTO> traslados(@PathVariable @Positive Long id) {
        return service.obtenerTraslados(id);
    }

    @GetMapping("/eventos")
    public SeguimientoPaginaDTO eventos(
            @PathVariable @Positive Long id, @RequestParam(required = false) String cursor) {
        return service.obtenerEventos(id, cursor);
    }
}
