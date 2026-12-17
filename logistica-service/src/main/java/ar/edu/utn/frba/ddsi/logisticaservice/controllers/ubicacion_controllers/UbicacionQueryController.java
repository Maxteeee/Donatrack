package ar.edu.utn.frba.ddsi.logisticaservice.controllers.ubicacion_controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.UbicacionDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.UbicacionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(
        name = "Ubicaciones - Consultas",
        description = "Endpoints para consultar posiciones GPS de camiones")
@RequestMapping("/camiones")
@RequiredArgsConstructor
public class UbicacionQueryController {

    private final UbicacionService ubicacionService;

    @GetMapping("/ubicaciones")
    public List<UbicacionDTO> obtenerTodas() {
        return ubicacionService.obtenerTodasLasPosiciones();
    }

    @GetMapping("/{id}/ubicacion")
    public UbicacionDTO obtenerPorCamion(@PathVariable String id) {
        return ubicacionService.obtenerUltimaPosicion(id);
    }
}
