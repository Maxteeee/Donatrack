package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Estadisticas.EstadisticasResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Estadísticas", description = "Endpoints para estadísticas generales de la plataforma")
@RequestMapping("/estadisticas")
public class EstadisticasController {

    private final DonacionSegmentadaRepository donacionSegmentadaRepository;
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;

    public EstadisticasController(
            DonacionSegmentadaRepository donacionSegmentadaRepository,
            EntidadBeneficiariaRepository entidadBeneficiariaRepository) {
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
    }

    @GetMapping
    public EstadisticasResponseDTO obtenerEstadisticas() {
        long totalDonaciones = donacionSegmentadaRepository.contarTodas();
        long totalEntidades = entidadBeneficiariaRepository.contarTodas();
        return new EstadisticasResponseDTO(totalDonaciones, totalEntidades);
    }
}
