package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoPaginaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoSegmentoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.DonacionEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaPortalService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@Tag(
        name = "Portal de entidad beneficiaria",
        description = "Lecturas propias de una entidad beneficiaria")
@RequestMapping("/entidades-beneficiarias/{id}")
public class EntidadBeneficiariaPortalController {

    private final EntidadBeneficiariaPortalService service;

    public EntidadBeneficiariaPortalController(EntidadBeneficiariaPortalService service) {
        this.service = service;
    }

    @GetMapping("/necesidades")
    public List<NecesidadEntidadResponseDTO> listarNecesidades(@PathVariable @Positive Long id) {
        return service.listarNecesidades(id);
    }

    @GetMapping("/donaciones")
    public List<DonacionEntidadResponseDTO> listarDonaciones(@PathVariable @Positive Long id) {
        return service.listarDonaciones(id);
    }

    @GetMapping("/seguimiento")
    public List<SeguimientoSegmentoDTO> traslados(@PathVariable @Positive Long id) {
        return service.obtenerTraslados(id);
    }

    @GetMapping("/seguimiento/eventos")
    public SeguimientoPaginaDTO eventos(
            @PathVariable @Positive Long id, @RequestParam(required = false) String cursor) {
        return service.obtenerEventos(id, cursor);
    }
}
