package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntidadBeneficiariaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.IncentivosResumenDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadActivaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NotificacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoDonanteService;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

@Controller
public class DonacionesController {

    private final DonacionesRestClient donacionesRestClient;
    private final EntidadesBeneficiariasRestClient entidadesBeneficiariasRestClient;
    private final IncentivosRestClient incentivosRestClient;
    private final NotificacionesRestClient notificacionesRestClient;
    private final LogisticaRestClient logisticaRestClient;
    private final PerfilActualService perfilActualService;
    private final SeguimientoDonanteService seguimientoService;
    private final ObjectMapper objectMapper;

    public DonacionesController(
            DonacionesRestClient donacionesRestClient,
            EntidadesBeneficiariasRestClient entidadesBeneficiariasRestClient,
            IncentivosRestClient incentivosRestClient,
            NotificacionesRestClient notificacionesRestClient,
            LogisticaRestClient logisticaRestClient,
            PerfilActualService perfilActualService,
            SeguimientoDonanteService seguimientoService,
            ObjectMapper objectMapper) {
        this.donacionesRestClient = donacionesRestClient;
        this.entidadesBeneficiariasRestClient = entidadesBeneficiariasRestClient;
        this.incentivosRestClient = incentivosRestClient;
        this.notificacionesRestClient = notificacionesRestClient;
        this.logisticaRestClient = logisticaRestClient;
        this.perfilActualService = perfilActualService;
        this.seguimientoService = seguimientoService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/donante/mis-donaciones")
    public String misDonaciones(Model model) {
        List<DonacionDTO> donaciones =
                perfilActualService
                        .donanteActualId()
                        .map(donacionesRestClient::obtenerDonacionesPorDonante)
                        .orElse(List.of());
        donaciones = agregarFotosEntregas(donaciones);
        List<String> entidadesAyudadas =
                donaciones.stream()
                        .filter(donacion -> donacion.estado() == EstadoDonacion.ENTREGADA)
                        .map(DonacionDTO::entidadDestino)
                        .filter(nombre -> nombre != null && !nombre.isBlank())
                        .distinct()
                        .sorted()
                        .toList();
        model.addAttribute("donaciones", donaciones);
        model.addAttribute("entidadesAyudadas", entidadesAyudadas);
        model.addAttribute("cssAdicional", "donante.css");
        return "donante/mis-donaciones";
    }

    private List<DonacionDTO> agregarFotosEntregas(List<DonacionDTO> donaciones) {
        if (donaciones.isEmpty()) return donaciones;
        try {
            Map<Long, List<String>> fotosPorDonacion = new java.util.HashMap<>();
            logisticaRestClient
                    .obtenerEntregasEntregadas()
                    .forEach(
                            entrega ->
                                    entrega.donacionIds()
                                            .forEach(
                                                    id ->
                                                            fotosPorDonacion
                                                                    .computeIfAbsent(
                                                                            id,
                                                                            key ->
                                                                                    new java.util
                                                                                            .ArrayList<>())
                                                                    .addAll(entrega.fotos())));
            return donaciones.stream()
                    .map(
                            donacion ->
                                    donacion.conFotosEntrega(
                                            fotosPorDonacion
                                                    .getOrDefault(donacion.id(), List.of())
                                                    .stream()
                                                    .filter(foto -> foto != null && !foto.isBlank())
                                                    .distinct()
                                                    .toList()))
                    .toList();
        } catch (RuntimeException ex) {
            return donaciones;
        }
    }

    @GetMapping("/donante/entidades-beneficiarias")
    public String entidadesBeneficiarias(Model model) {
        List<EntidadBeneficiariaDTO> entidades =
                entidadesBeneficiariasRestClient.obtenerEntidadesBeneficiarias();

        model.addAttribute("entidades", entidades);
        model.addAttribute("categorias", categoriasParaFiltro(entidades));
        model.addAttribute("cssAdicional", "donante.css");

        return "donante/entidades-beneficiarias";
    }

    private List<String> categoriasParaFiltro(List<EntidadBeneficiariaDTO> entidades) {
        Stream<String> delCatalogo;
        try {
            delCatalogo =
                    donacionesRestClient.obtenerSubcategorias().stream()
                            .map(SubcategoriaDTO::categoriaNombre);
        } catch (RuntimeException ex) {
            delCatalogo = Stream.empty();
        }
        return Stream.concat(
                        delCatalogo,
                        entidades.stream().flatMap(entidad -> entidad.categorias().stream()))
                .filter(categoria -> categoria != null && !categoria.isBlank())
                .distinct()
                .sorted()
                .toList();
    }

    @GetMapping("/donante/entidades-beneficiarias/{id}")
    public String detalleEntidadBeneficiaria(@PathVariable Long id, Model model) {
        EntidadBeneficiariaDTO entidad =
                entidadesBeneficiariasRestClient.obtenerEntidadBeneficiaria(id);
        Map<String, List<NecesidadActivaEntidadDTO>> necesidadesPorCategoria =
                entidad.necesidadesActivas().stream()
                        .collect(
                                Collectors.groupingBy(
                                        NecesidadActivaEntidadDTO::categoria,
                                        TreeMap::new,
                                        Collectors.toList()));

        model.addAttribute("entidad", entidad);
        model.addAttribute("necesidadesPorCategoria", necesidadesPorCategoria);
        model.addAttribute("cssAdicional", "donante.css");
        return "donante/entidad-beneficiaria-detalle";
    }

    @GetMapping("/donante/incentivos")
    public String incentivos(Model model) {
        Optional<Long> donanteId = perfilActualService.donanteActualId();
        IncentivosResumenDTO resumen = new IncentivosResumenDTO(0, 0, List.of(), List.of());
        if (donanteId.isEmpty()) {
            // El usuario todavía no tiene perfil de donante
            model.addAttribute("sinPerfilIncentivos", true);
        } else {
            try {
                resumen = incentivosRestClient.obtenerProgresoIncentivos(donanteId.get());
            } catch (ResponseStatusException ex) {
                if (ex.getStatusCode().value() != 404) throw ex;
                // El donante no tiene perfil en incentivos
                model.addAttribute("sinPerfilIncentivos", true);
            }
        }
        model.addAttribute("resumenIncentivos", resumen);
        model.addAttribute("cssAdicional", "donante.css");
        return "donante/incentivos";
    }

    @GetMapping("/donante/mapa-seguimiento")
    public String mapaSeguimiento(Model model) {
        SeguimientoMapaDTO seguimiento;
        try {
            seguimiento = seguimientoService.obtener(donanteIdOLanzar(), true);
        } catch (ResponseStatusException ex) {
            seguimiento = SeguimientoMapaDTO.error(ex.getReason());
        }
        model.addAttribute("seguimiento", seguimiento);
        model.addAttribute("seguimientoJson", objectMapper.writeValueAsString(seguimiento));
        model.addAttribute(
                "eventos",
                seguimiento.historial() == null ? List.of() : seguimiento.historial().eventos());
        model.addAttribute("mapaSeguimiento", true);
        model.addAttribute("cssAdicional", "donante.css");
        return "donante/mapa-seguimiento";
    }

    @GetMapping("/donante/mapa-seguimiento/datos")
    @ResponseBody
    public SeguimientoMapaDTO datosSeguimiento(
            @RequestParam(defaultValue = "true") boolean incluirEventos) {
        return seguimientoService.obtener(donanteIdOLanzar(), incluirEventos);
    }

    @GetMapping("/donante/mapa-seguimiento/eventos")
    @ResponseBody
    public SeguimientoMapaDTO.PaginaHistorial historialSeguimiento(
            @RequestParam(required = false) String cursor) {
        return seguimientoService.obtenerEventos(donanteIdOLanzar(), cursor);
    }

    @GetMapping("/donante/notificaciones")
    public String notificaciones(Model model) {
        List<NotificacionDTO> notificaciones = List.of();
        try {
            Long donanteId =
                    perfilActualService
                            .donanteActualId()
                            .orElseThrow(
                                    () ->
                                            new ResponseStatusException(
                                                    HttpStatus.NOT_FOUND,
                                                    "Tu usuario no tiene un perfil de donante asociado."));
            notificaciones = notificacionesRestClient.obtenerNotificacionesPorDonante(donanteId);
        } catch (ResponseStatusException ex) {
            model.addAttribute("sinDatos", true);
            model.addAttribute(
                    "error",
                    ex.getStatusCode() == HttpStatus.NOT_FOUND
                            ? "Tu usuario no tiene un perfil de donante asociado."
                            : "No pudimos cargar tus notificaciones. Probá de nuevo en unos minutos.");
        }
        long noLeidas = notificaciones.stream().filter(n -> !n.isLeida()).count();

        model.addAttribute("notificaciones", notificaciones);
        model.addAttribute("noLeidas", noLeidas);
        model.addAttribute("cssAdicional", "donante.css");
        return "donante/notificaciones";
    }

    @PostMapping("/donante/notificaciones/leidas")
    public String marcarTodasComoLeidas() {
        perfilActualService
                .donanteActualId()
                .ifPresent(notificacionesRestClient::marcarTodasComoLeidasPorDonante);
        return "redirect:/donante/notificaciones";
    }

    /**
     * Id del perfil de donante del usuario autenticado. El id de la cuenta en autenticación no es
     * el id del donante, así que se resuelve contra donaciones; sin perfil, la página responde 404.
     */
    private Long donanteIdOLanzar() {
        return perfilActualService
                .donanteActualId()
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "No se encontró tu perfil de donante"));
    }
}
