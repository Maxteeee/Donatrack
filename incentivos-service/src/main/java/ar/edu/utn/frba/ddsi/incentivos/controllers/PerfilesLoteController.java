package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilesLoteService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
public class PerfilesLoteController {
    private final PerfilesLoteService service;

    public PerfilesLoteController(PerfilesLoteService service) {
        this.service = service;
    }

    @PostMapping("/perfiles/lote")
    public List<Lotes.Resultado> crear(@RequestBody List<Lotes.Perfil> registros) {
        return service.crear(registros);
    }
}
