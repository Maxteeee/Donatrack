package ar.edu.utn.frba.ddsi.logisticaservice.controllers;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.EntregaEntidadDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.EntregasEntidadService;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/entidades/{entidadId}/entregas")
@Tag(name = "Entregas por entidad", description = "Entregas con destino a una entidad beneficiaria")
public class EntregasEntidadController {

    private final EntregasEntidadService service;

    public EntregasEntidadController(EntregasEntidadService service) {
        this.service = service;
    }

    @GetMapping
    public List<EntregaEntidadDTO> obtenerPorEntidad(@PathVariable Long entidadId) {
        return service.obtenerPorEntidad(entidadId);
    }
}
