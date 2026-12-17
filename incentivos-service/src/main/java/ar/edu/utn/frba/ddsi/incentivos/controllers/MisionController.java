package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.MisionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Misiones", description = "Endpoints para la gestion de misiones")
@RequestMapping("/api/misiones")
public class MisionController {

    private final MisionService misionService;

    public MisionController(MisionService misionService) {
        this.misionService = misionService;
    }

    @GetMapping
    public ResponseEntity<List<MisionResponseDTO>> listarMisiones() {
        List<MisionResponseDTO> misiones = misionService.obtenerTodasLasMisiones();
        return ResponseEntity.ok(misiones);
    }

    @PostMapping
    public ResponseEntity<MisionResponseDTO> crearMision(@RequestBody MisionRequestDTO dto) {
        MisionResponseDTO nueva = misionService.crearMision(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(nueva);
    }

    @GetMapping("/{id}")
    public ResponseEntity<MisionResponseDTO> obtenerMision(@PathVariable Long id) {
        return ResponseEntity.ok(misionService.obtenerMisionPorId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MisionResponseDTO> actualizarMision(
            @PathVariable Long id, @RequestBody MisionRequestDTO dto) {
        return ResponseEntity.ok(misionService.actualizarMision(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarMision(@PathVariable Long id) {
        misionService.eliminarMision(id);
        return ResponseEntity.noContent().build();
    }
}
