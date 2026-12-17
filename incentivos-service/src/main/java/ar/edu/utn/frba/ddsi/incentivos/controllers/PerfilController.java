package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.PerfilRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.IncentivosResumenResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MetricasAcumuladasResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MetricasMensualesResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.PerfilResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosResumenService;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Tag(name = "Perfiles", description = "Endpoints para la gestion de perfiles")
@RequestMapping("/incentivos")
@RequiredArgsConstructor
public class PerfilController {

    private final PerfilService perfilService;
    private final IncentivosResumenService incentivosResumenService;

    @GetMapping("/{donanteId}/resumen")
    public ResponseEntity<IncentivosResumenResponseDTO> obtenerResumen(
            @PathVariable Long donanteId) {
        return ResponseEntity.ok(incentivosResumenService.obtenerResumen(donanteId));
    }

    @PostMapping("/perfil")
    public ResponseEntity<PerfilResponseDTO> crearPerfil(@RequestBody PerfilRequestDTO request) {
        PerfilResponseDTO perfil = perfilService.crearPerfil(request);
        return ResponseEntity.ok().body(perfil);
    }

    @GetMapping("/perfil/{id}")
    public ResponseEntity<PerfilResponseDTO> obtenerPerfil(@PathVariable Long id) {
        PerfilResponseDTO perfil = perfilService.obtenerPerfil(id);
        return ResponseEntity.ok().body(perfil);
    }

    @PostMapping("/{id}/donacion/registrar")
    public ResponseEntity<Void> registrar(
            @PathVariable Long id, @RequestBody RegistrarDonacionRequestDTO request) {

        perfilService.registrar(id, request);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/donacion/confirmar")
    public ResponseEntity<Void> confirmar(
            @PathVariable Long id, @RequestBody ConfirmarDonacionRequestDTO request) {
        perfilService.confirmar(id, request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/misiones")
    public ResponseEntity<MisionesResponseDTO> obtenerMisiones(
            @PathVariable Long id, @RequestParam boolean completadas) {

        return ResponseEntity.ok(perfilService.obtenerMisiones(id, completadas));
    }

    @GetMapping("/{id}/metricas/acumuladas")
    public ResponseEntity<MetricasAcumuladasResponseDTO> obtenerMetricasAcumuladas(
            @PathVariable Long id) {
        MetricasAcumuladasResponseDTO respuesta = perfilService.obtenerMetricasAcumuladas(id);
        return ResponseEntity.ok(respuesta);
    }

    @GetMapping("/{id}/metricas/mensuales")
    public ResponseEntity<MetricasMensualesResponseDTO> obtenerMetricasActuales(
            @PathVariable Long id) {
        MetricasMensualesResponseDTO respuesta = perfilService.obtenerMetricasActuales(id);
        return ResponseEntity.ok(respuesta);
    }
}
