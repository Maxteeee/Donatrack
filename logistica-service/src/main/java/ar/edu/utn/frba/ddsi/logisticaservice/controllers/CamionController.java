package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.CamionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.CamionResponseDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.CamionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Camiones", description = "Endpoints para la gestion de Camiones")
@RequestMapping("/camiones")
@RequiredArgsConstructor
public class CamionController {

    private final CamionService camionService;

    @PostMapping
    public ResponseEntity<CamionResponseDTO> crear(@Valid @RequestBody CamionRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(camionService.crearCamion(dto));
    }

    @GetMapping
    public ResponseEntity<List<CamionResponseDTO>> obtenerTodos() {
        return ResponseEntity.ok(camionService.obtenerTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<CamionResponseDTO> obtenerPorId(@PathVariable String id) {
        return ResponseEntity.ok(camionService.obtenerPorId(id));
    }

    @GetMapping("/chofer/{choferId}")
    public ResponseEntity<CamionResponseDTO> obtenerPorChofer(@PathVariable String choferId) {
        return ResponseEntity.ok(camionService.obtenerPorChofer(choferId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CamionResponseDTO> actualizar(
            @PathVariable String id, @Valid @RequestBody CamionRequestDTO dto) {
        return ResponseEntity.ok(camionService.modificarCamion(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable String id) {
        camionService.eliminarCamion(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/iniciar-ruta")
    public ResponseEntity<Void> iniciarRuta(@PathVariable String id) {
        camionService.iniciarRuta(id);
        return ResponseEntity.status(HttpStatus.OK).build();
    }

    @PostMapping("/chofer/{choferId}/iniciar-ruta")
    public ResponseEntity<Void> iniciarRutaDeChofer(@PathVariable String choferId) {
        camionService.iniciarRutaDeChofer(choferId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/finalizar-ruta")
    public ResponseEntity<Void> FinalizarRuta(@PathVariable String id) {
        camionService.FinalizarRuta(id);
        return ResponseEntity.status(HttpStatus.OK).build();
    }
}
