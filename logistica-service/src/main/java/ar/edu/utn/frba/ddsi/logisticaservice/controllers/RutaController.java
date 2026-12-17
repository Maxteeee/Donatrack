package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Ruta;
import ar.edu.utn.frba.ddsi.logisticaservice.services.RutaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/rutas")
@Tag(name = "Rutas", description = "Consulta de rutas de entrega")
public class RutaController {

    private final RutaService rutaService;

    public RutaController(RutaService rutaService) {
        this.rutaService = rutaService;
    }

    @GetMapping
    public List<Ruta> obtenerTodas() {
        return rutaService.obtenerTodas();
    }

    @GetMapping("/{id}")
    public Ruta buscarPorId(@PathVariable String id) {
        return rutaService.buscarPorId(id);
    }

    @DeleteMapping("/{id}")
    public void eliminarPorId(@PathVariable String id) {
        rutaService.eliminarPorId(id);
    }

    // Testing
    @PostMapping("/planificar-dia-siguiente")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void planificarDiaSiguiente() {
        rutaService.planificarRutasDelDiaSiguiente();
    }
}
