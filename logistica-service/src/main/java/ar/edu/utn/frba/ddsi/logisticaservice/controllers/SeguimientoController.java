package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.SeguimientoResponseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.SeguimientoService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/seguimiento")
public class SeguimientoController {
    private final SeguimientoService service;

    public SeguimientoController(SeguimientoService service) {
        this.service = service;
    }

    @GetMapping("/entregas")
    public SeguimientoResponseDTO entregas(@RequestParam List<Long> donacionIds) {
        return service.obtener(donacionIds);
    }
}
