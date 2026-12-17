package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.*;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@Tag(
        name = "Entidades beneficiarias",
        description = "Endpoints para la gestion de entidades beneficiarias")
@RequestMapping("/entidades-beneficiarias")
public class EntidadBeneficiariaController {

    private final EntidadBeneficiariaService service;

    public EntidadBeneficiariaController(EntidadBeneficiariaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EntidadBeneficiariaDetalleDTO crear(
            @RequestBody @Valid CrearEntidadBeneficiariaRequestDTO request) {
        return service.crear(request);
    }

    @GetMapping("/{id}")
    public EntidadBeneficiariaDetalleDTO buscarPorId(@PathVariable @Positive Long id) {
        return service.buscarPorId(id);
    }

    @GetMapping("/por-usuario-auth/{usuarioAuthId}")
    public EntidadBeneficiariaDetalleDTO buscarPorUsuarioAuthId(
            @PathVariable @Positive Long usuarioAuthId) {
        return service.buscarPorUsuarioAuthId(usuarioAuthId);
    }

    @GetMapping
    public List<EntidadBeneficiariaNecesidadesResponseDTO> listarConNecesidadesActivas() {
        return service.listarConNecesidadesActivas();
    }

    @GetMapping("/{id}/necesidades-activas")
    public EntidadBeneficiariaNecesidadesResponseDTO buscarConNecesidadesActivas(
            @PathVariable @Positive Long id) {
        return service.buscarConNecesidadesActivas(id);
    }

    @PatchMapping("/{id}")
    public EntidadBeneficiariaDetalleDTO actualizar(
            @PathVariable @Positive Long id,
            @RequestBody @Valid ActualizarEntidadBeneficiariaRequestDTO request) {
        return service.actualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable @Positive Long id) {
        service.eliminar(id);
    }

    // ENDPOINTS sub recurso representante
    @PostMapping("/{id}/representantes")
    public EntidadBeneficiariaDetalleDTO agregarRepresentante(
            @PathVariable @Positive Long id, @RequestBody @Valid RepresentanteDTO request) {
        return service.agregarRepresentante(id, request);
    }

    @GetMapping("/{id}/representantes")
    public List<RepresentanteDTO> obtenerRepresentantes(@PathVariable @Positive Long id) {
        return service.obtenerRepresentantes(id);
    }

    @DeleteMapping("/{entidad_id}/representantes/{rep_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public EntidadBeneficiariaDetalleDTO eliminarRepresentante(
            @PathVariable @Positive Long entidad_id, @PathVariable @Positive Long rep_id) {
        return service.eliminarRepresentante(entidad_id, rep_id);
    }
}
