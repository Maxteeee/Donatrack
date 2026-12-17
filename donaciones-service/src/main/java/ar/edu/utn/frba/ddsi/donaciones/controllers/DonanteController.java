package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDonanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionSegmentadaService;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportacionDonantesService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@Validated
@Tag(name = "Donantes", description = "Endpoints para la gestion de donantes")
@RequestMapping("/donantes")
public class DonanteController {

    private final DonanteService donanteService;
    private final DonacionSegmentadaService donacionSegmentadaService;
    private final ImportacionDonantesService importacionDonantesService;

    public DonanteController(
            DonanteService donanteService,
            DonacionSegmentadaService donacionSegmentadaService,
            ImportacionDonantesService importacionDonantesService) {
        this.donanteService = donanteService;
        this.donacionSegmentadaService = donacionSegmentadaService;
        this.importacionDonantesService = importacionDonantesService;
    }

    @GetMapping
    public List<DonanteResumenDTO> listar(@RequestParam(required = false) String buscar) {
        if (buscar != null) {
            return donanteService.buscar(buscar);
        }
        return donanteService.listar();
    }

    @PostMapping("/humanos")
    @ResponseStatus(HttpStatus.CREATED)
    public DonanteDetalleDTO crearHumano(@RequestBody @Valid CrearDonanteHumanoRequestDTO request) {
        return donanteService.crearHumano(request);
    }

    @PostMapping("/juridicos")
    @ResponseStatus(HttpStatus.CREATED)
    public DonanteDetalleDTO crearJuridico(
            @RequestBody @Valid CrearDonanteJuridicoRequestDTO request) {
        return donanteService.crearJuridico(request);
    }

    @PostMapping("/importar-csv")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ImportacionDonantesResponseDTO importarCsv(
            @RequestParam("archivo") MultipartFile archivo) throws IOException {
        if (archivo.isEmpty()) {
            throw new BusinessRuleException("El archivo CSV está vacío");
        }
        return importacionDonantesService.importar(
                archivo.getOriginalFilename(), archivo.getBytes());
    }

    @PostMapping("/{id}/medios-de-contacto")
    public DonanteDetalleDTO agregarMedio(
            @PathVariable @Positive Long id,
            @RequestBody @Valid CrearMedioContactoRequestDTO request) {
        return donanteService.agregarMedioDeContacto(id, request);
    }

    // Endpoint exclusivo de juridico
    @PostMapping("/{id}/representantes")
    public DonanteDetalleDTO agregarRepresentante(
            @PathVariable @Positive Long id, @RequestBody @Valid RepresentanteDTO request) {
        return donanteService.agregarRepresentante(id, request);
    }

    @GetMapping("/{id}")
    public DonanteDetalleDTO buscarPorId(@PathVariable @Positive Long id) {
        return donanteService.buscarPorId(id);
    }

    @GetMapping("/por-usuario-auth/{usuarioAuthId}")
    public DonanteDetalleDTO buscarPorUsuarioAuthId(@PathVariable @Positive Long usuarioAuthId) {
        return donanteService.buscarPorUsuarioAuthId(usuarioAuthId);
    }

    @GetMapping("/{id}/donaciones")
    public List<DonacionDonanteResponseDTO> listarDonaciones(@PathVariable @Positive Long id) {
        return donacionSegmentadaService.listarPorDonante(id);
    }

    @GetMapping("/{id}/representantes")
    public List<RepresentanteResponseDTO> obtenerRepresentantes(@PathVariable @Positive Long id) {
        return donanteService.obtenerRepresentantes(id);
    }

    @PatchMapping("/{id}/medios-de-contacto")
    public DonanteDetalleDTO actualizarMedios(
            @PathVariable @Positive Long id,
            @RequestBody @Valid ActualizarMediosRequestDTO request) {
        return donanteService.actualizarMedios(id, request);
    }

    @PatchMapping("/{donante_id}/medios-de-contacto/{medio_id}")
    public DonanteDetalleDTO actualizarMedios(
            @PathVariable @Positive Long donante_id,
            @PathVariable @Positive Long medio_id,
            @RequestBody @Valid MedioDeContactoDTO request) {
        return donanteService.actualizarMedioDeContacto(donante_id, medio_id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable @Positive Long id) {
        donanteService.eliminar(id);
    }

    @DeleteMapping("/{donante_id}/medios-de-contacto/{medio_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public DonanteDetalleDTO eliminarMedio(
            @PathVariable @Positive Long donante_id, @PathVariable @Positive Long medio_id) {
        return donanteService.eliminarMedioDeContacto(donante_id, medio_id);
    }

    @DeleteMapping("/{donante_id}/representantes/{representante_id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public DonanteDetalleDTO eliminarRepresentante(
            @PathVariable @Positive Long donante_id,
            @PathVariable @Positive Long representante_id) {
        return donanteService.eliminarRepresentante(donante_id, representante_id);
    }

    // ENDPOINT PARA PROBAR LA INACTIVADA ---- SACAR DESPUES
    @PostMapping("/{id}/inactivar")
    public void inactivar(@PathVariable @Positive Long id) {
        donanteService.inactivar(id);
    }
}
