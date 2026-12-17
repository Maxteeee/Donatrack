package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.ReporteNoRecibidaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntregaEntregadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Entrega;
import ar.edu.utn.frba.ddsi.logisticaservice.services.EntregaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/entregas")
@Tag(name = "Entregas", description = "Operaciones sobre entregas")
public class EntregaController {

    private final EntregaService entregaService;

    public EntregaController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    // Testing
    @PostMapping("/crear-desde-asignadas")
    @ResponseStatus(HttpStatus.CREATED)
    public void crearEntregasDesdeDonacionesAsignadas() {
        entregaService.crearEntregasDesdeDonacionesAsignadas();
    }

    @GetMapping
    public List<Entrega> obtenerTodas() {
        return entregaService.obtenerTodas();
    }

    // Público: lo consume la landing anónima (galería y mapa).
    @GetMapping("/entregadas")
    public List<EntregaEntregadaDTO> obtenerEntregadas() {
        return entregaService.obtenerEntregadas();
    }

    @GetMapping("/{id}")
    public Entrega buscarPorId(@PathVariable Long id) {
        return entregaService.buscarPorId(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminarPorId(@PathVariable Long id) {
        entregaService.eliminarPorId(id);
    }

    @PostMapping("/{id}/fotos")
    public void subirFotos(@PathVariable Long id, @RequestBody List<String> urls) {
        entregaService.cargarFotosEntrega(id, urls);
    }

    @PostMapping("/{id}/no-recibida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reportarNoRecibida(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid ReporteNoRecibidaRequestDTO reporte) {
        entregaService.reportarNoRecibida(id, reporte == null ? null : reporte.motivo());
    }

    @PostMapping("/{id}/reintegrar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reintegrarADeposito(@PathVariable Long id) {
        entregaService.reintegrarADeposito(id);
    }

    @PostMapping("/{id}/confirmar-recepcion")
    @ResponseStatus(HttpStatus.OK)
    public void confirmarEntrega(@PathVariable Long id) {
        entregaService.confirmarRecepcion(id);
    }
}
