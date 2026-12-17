package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.ImportacionResumen;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportacionDonantesService;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/importaciones")
public class ImportacionesController {
    private final ImportacionDonantesService service;

    public ImportacionesController(ImportacionDonantesService service) {
        this.service = service;
    }

    @GetMapping
    public ImportacionDonantesService.Historial listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.listar(page, size);
    }

    @GetMapping("/{id}")
    public ImportacionResumen obtener(@PathVariable UUID id) {
        return service.obtener(id);
    }
}
