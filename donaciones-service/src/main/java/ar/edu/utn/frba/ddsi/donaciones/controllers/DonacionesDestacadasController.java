package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDestacadaResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.PeriodoDestacadas;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Entregada;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DonacionesDestacadasController {
    private final DonacionSegmentadaRepository repository;

    public DonacionesDestacadasController(DonacionSegmentadaRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/donaciones/destacadas")
    @Transactional(readOnly = true)
    public List<DonacionDestacadaResponseDTO> obtenerDestacadas() {
        var hoy = PeriodoDestacadas.hoy();
        return repository
                .buscarDestacadas(hoy.minusDays(29), hoy, new Entregada(), PageRequest.of(0, 10))
                .stream()
                .map(
                        d ->
                                new DonacionDestacadaResponseDTO(
                                        d.getId(),
                                        d.getDonacionOrigen().getDescripcion(),
                                        d.getSubCategoria().getCategoria().getNombre(),
                                        d.getEntidadAsignada().getRazonSocial(),
                                        d.getFecha()))
                .toList();
    }
}
