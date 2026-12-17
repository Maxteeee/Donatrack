package ar.edu.utn.frba.ddsi.logisticaservice.controllers.ubicacion_controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.simulator.CamionSimulador;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(
        name = "Ubicaciones - Simulación",
        description = "Endpoints para controlar el simulador de camiones (Pruebas)")
@RequestMapping("/camiones")
@RequiredArgsConstructor
public class CamionSimulacionController {

    private final CamionSimulador camionSimulador;

    @PostMapping("/{id}/ubicacion/simular/iniciar")
    public ResponseEntity<Void> iniciarSimulacion(@PathVariable String id) {
        camionSimulador.iniciar(id);
        return ResponseEntity.accepted().build();
    }

    @PostMapping("/{id}/ubicacion/simular/detener")
    public ResponseEntity<Void> detenerSimulacion(@PathVariable String id) {
        camionSimulador.detener(id);
        return ResponseEntity.accepted().build();
    }
}
