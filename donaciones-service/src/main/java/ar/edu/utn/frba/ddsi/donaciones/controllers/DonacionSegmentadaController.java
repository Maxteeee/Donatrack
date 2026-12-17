package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.*;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionSegmentadaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@Tag(
        name = "Donaciones segmentadas",
        description = "Endpoints para la gestion de donaciones segmentadas")
@RequestMapping("/donaciones-segmentadas")
public class DonacionSegmentadaController {

    private final DonacionSegmentadaService donacionSegmentadaService;

    public DonacionSegmentadaController(DonacionSegmentadaService donacionSegmentadaService) {
        this.donacionSegmentadaService = donacionSegmentadaService;
    }

    @PostMapping("/detalles-mapa")
    public List<DetalleMapaDTO> detallesMapa(
            @RequestBody @NotNull List<@NotNull @Positive Long> ids) {
        return donacionSegmentadaService.detallesMapa(ids);
    }

    @PatchMapping("/{id}/destacada")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void actualizarDestacada(
            @PathVariable @Positive Long id,
            @RequestBody @Valid ActualizarDestacadaRequestDTO request) {
        donacionSegmentadaService.actualizarDestacada(id, request.esDestacada());
    }

    @PatchMapping("/{id}/estado")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarEstado(
            @PathVariable @Positive Long id,
            @RequestBody @Valid ActualizarEstadoDonacionRequestDTO request) {
        donacionSegmentadaService.aplicarEvento(id, request);
    }

    @GetMapping("/{id}")
    public DonacionSegmentadaDetalleResponseDTO buscarPorId(@PathVariable @Positive Long id) {
        return donacionSegmentadaService.buscarPorId(id);
    }

    @GetMapping("/{id}/historial")
    public List<ActualizarEstadoDonacionResponseDTO> obtenerHistorial(
            @PathVariable @Positive Long id) {
        return donacionSegmentadaService.obtenerHistorial(id);
    }

    @GetMapping
    public List<DonacionAsignadaResponseDTO> listarPorEstado(@RequestParam String estado) {
        return donacionSegmentadaService.listarPorEstado(estado);
    }

    @GetMapping("/gestion")
    public List<DonacionDepositoResponseDTO> listarParaGestion(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate fechaVencimiento) {
        return donacionSegmentadaService.listarParaGestion(estado, fechaVencimiento);
    }

    @PatchMapping("/volumen-estado")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarEstadosEnVolumen(
            @RequestBody @Valid ActualizarEstadosDonacionesEnMasaRequestDTO request) {
        donacionSegmentadaService.aplicarEventoEnMasa(request);
    }
}
