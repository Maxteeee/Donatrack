package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionRecienteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Últimas donaciones asignadas a una entidad, para la sección "Donaciones recientes" de la landing
 * pública. No expone datos del donante.
 */
@RestController
@Tag(
        name = "Donaciones recientes",
        description = "Últimas donaciones con entidad asignada para la landing pública")
@RequestMapping("/donaciones/recientes")
public class DonacionesRecientesController {

    private static final int LIMITE_POR_DEFECTO = 10;
    private static final int LIMITE_MAXIMO = 50;

    private final DonacionSegmentadaRepository donacionSegmentadaRepository;

    public DonacionesRecientesController(
            DonacionSegmentadaRepository donacionSegmentadaRepository) {
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
    }

    @GetMapping
    public List<DonacionRecienteResponseDTO> obtenerRecientes(
            @RequestParam(required = false) Integer limite) {
        int tamanio =
                limite == null ? LIMITE_POR_DEFECTO : Math.max(1, Math.min(limite, LIMITE_MAXIMO));
        return donacionSegmentadaRepository.buscarRecientes(PageRequest.of(0, tamanio)).stream()
                .map(this::aRespuesta)
                .toList();
    }

    private DonacionRecienteResponseDTO aRespuesta(DonacionSegmentada donacion) {
        return new DonacionRecienteResponseDTO(
                donacion.getId(),
                donacion.getDonacionOrigen().getDescripcion(),
                donacion.getSubCategoria().getCategoria().getNombre(),
                donacion.getEntidadAsignada().getRazonSocial(),
                donacion.getFecha());
    }
}
