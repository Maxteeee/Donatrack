package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.InsigniaRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.InsigniaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.InsigniaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Insignias", description = "Endpoints para la gestion de insignias")
@RequestMapping("/api/insignias")
public class InsigniaController {

    private final InsigniaService insigniaService;

    public InsigniaController(InsigniaService insigniaService) {
        this.insigniaService = insigniaService;
    }

    @GetMapping
    public ResponseEntity<List<InsigniaResponseDTO>> listarInsignias() {
        List<InsigniaResponseDTO> insignias = insigniaService.obtenerTodasLasInsignias();
        return ResponseEntity.ok(insignias);
    }

    @PostMapping
    public ResponseEntity<InsigniaResponseDTO> crearInsignia(@RequestBody InsigniaRequestDTO dto) {
        InsigniaResponseDTO nueva = insigniaService.crearInsignia(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(nueva);
    }

    @GetMapping("/{id}")
    public ResponseEntity<InsigniaResponseDTO> obtenerInsignia(@PathVariable Long id) {
        return ResponseEntity.ok(insigniaService.obtenerInsigniaPorId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InsigniaResponseDTO> actualizarInsignia(
            @PathVariable Long id, @RequestBody InsigniaRequestDTO dto) {
        return ResponseEntity.ok(insigniaService.actualizarInsignia(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarInsignia(@PathVariable Long id) {
        insigniaService.eliminarInsignia(id);
        return ResponseEntity.noContent().build();
    }
}
