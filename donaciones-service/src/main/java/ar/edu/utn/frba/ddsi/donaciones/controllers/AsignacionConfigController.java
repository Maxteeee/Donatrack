package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Config.ActualizarAsignacionConfigRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Config.AsignacionConfigDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionConfigService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/asignacion-config")
@Tag(
        name = "AsignacionConfig",
        description = "Administracion de la configuracion de los algoritmos de asignacion")
public class AsignacionConfigController {

    private final AsignacionConfigService configService;

    public AsignacionConfigController(AsignacionConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public AsignacionConfigDTO obtener() {
        return configService.obtenerConfiguracion();
    }

    @PutMapping
    public AsignacionConfigDTO actualizar(
            @Valid @RequestBody ActualizarAsignacionConfigRequestDTO requestDTO) {
        return configService.actualizarConfiguracion(requestDTO);
    }
}
