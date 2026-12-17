package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.EjecutarAlgoritmosRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.PropuestasResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.PropuestasService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/propuestas")
@Tag(name = "Propuestas", description = "Endpoints para la gestion de propuestas")
public class PropuestasController {

    private final PropuestasService propuestasService;

    public PropuestasController(PropuestasService propuestasService) {
        this.propuestasService = propuestasService;
    }

    // Ejecutar los algoritmos a demanda
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<PropuestasResponseDTO> ejecutarAlgoritmos(
            @Valid @RequestBody EjecutarAlgoritmosRequestDTO requestDTO) {
        return propuestasService.ejecutarAlgoritmos(requestDTO);
    }

    @GetMapping
    public List<PropuestasResponseDTO> obtenerTodas() {
        return propuestasService.obtenerTodas();
    }

    @GetMapping("/{id}")
    public PropuestasResponseDTO obtenerPorId(@PathVariable @Positive Long id) {
        return propuestasService.obtenerPorId(id);
    }
}
