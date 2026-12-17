package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NotificacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaOpcionDTO;
import ar.edu.utn.frba.ddsi.frontend.services.AlmacenFotosEntrega;
import ar.edu.utn.frba.ddsi.frontend.services.DonacionesEntidadService;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoEntidadService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import tools.jackson.databind.ObjectMapper;

@Controller
public class EntidadBeneficiariaController {
    private static final String CSS = "entidad-beneficiaria.css";
    private static final String NECESIDADES = "/entidad-beneficiaria/necesidades";
    private static final String DONACIONES = "/entidad-beneficiaria/donaciones-asignadas";

    private final EntidadRestClient entidadRestClient;
    private final NotificacionesRestClient notificacionesRestClient;
    private final PerfilActualService perfilActualService;
    private final DonacionesEntidadService donacionesService;
    private final SeguimientoEntidadService seguimientoService;
    private final ObjectMapper objectMapper;

    public EntidadBeneficiariaController(
            EntidadRestClient entidadRestClient,
            NotificacionesRestClient notificacionesRestClient,
            PerfilActualService perfilActualService,
            DonacionesEntidadService donacionesService,
            SeguimientoEntidadService seguimientoService,
            ObjectMapper objectMapper) {
        this.entidadRestClient = entidadRestClient;
        this.notificacionesRestClient = notificacionesRestClient;
        this.perfilActualService = perfilActualService;
        this.donacionesService = donacionesService;
        this.seguimientoService = seguimientoService;
        this.objectMapper = objectMapper;
    }

    // ── Necesidades ──

    @GetMapping(NECESIDADES)
    public String necesidades(Model model) {
        if (!model.containsAttribute("necesidadForm")) {
            model.addAttribute("necesidadForm", new NecesidadFormDTO());
        }
        return paginaNecesidades(model);
    }

    @PostMapping(NECESIDADES)
    public String crearNecesidad(
            @Valid @ModelAttribute("necesidadForm") NecesidadFormDTO form,
            BindingResult errores,
            Model model,
            RedirectAttributes flash) {
        if (errores.hasErrors()) {
            model.addAttribute("formularioAbierto", true);
            return paginaNecesidades(model);
        }
        try {
            entidadRestClient.crearNecesidad(entidadActual(), form);
        } catch (ResponseStatusException ex) {
            model.addAttribute("error", ex.getReason());
            model.addAttribute("formularioAbierto", true);
            return paginaNecesidades(model);
        }
        flash.addFlashAttribute("exito", "Necesidad registrada correctamente.");
        return "redirect:" + NECESIDADES;
    }

    @PostMapping(NECESIDADES + "/{id}/editar")
    public String editarNecesidad(
            @PathVariable Long id,
            @RequestParam String descripcion,
            @RequestParam(required = false) Double cantidad,
            RedirectAttributes flash) {
        if (descripcion.isBlank()
                || descripcion.length() > 255
                || (cantidad != null && cantidad <= 0)) {
            flash.addFlashAttribute(
                    "error",
                    "Revisá los datos: la descripción es obligatoria y la cantidad debe ser mayor a cero.");
            return "redirect:" + NECESIDADES;
        }
        try {
            NecesidadDTO necesidad = comprobarNecesidadPropia(id);
            if (necesidad.esRecurrente() && cantidad == null) {
                flash.addFlashAttribute("error", "Indicá una cantidad mayor a cero.");
                return "redirect:" + NECESIDADES;
            }
            entidadRestClient.actualizarNecesidad(id, descripcion, cantidad);
            flash.addFlashAttribute("exito", "Necesidad actualizada correctamente.");
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute("error", ex.getReason());
        }
        return "redirect:" + NECESIDADES;
    }

    @PostMapping(NECESIDADES + "/{id}/eliminar")
    public String eliminarNecesidad(@PathVariable Long id, RedirectAttributes flash) {
        try {
            comprobarNecesidadPropia(id);
            entidadRestClient.eliminarNecesidad(id);
            flash.addFlashAttribute("exito", "Necesidad eliminada.");
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute("error", ex.getReason());
        }
        return "redirect:" + NECESIDADES;
    }

    private String paginaNecesidades(Model model) {
        model.addAttribute("cssAdicional", CSS);
        model.addAttribute("jsAdicional", "necesidades.js");
        List<NecesidadDTO> necesidades;
        try {
            necesidades = entidadRestClient.obtenerNecesidades(entidadActual());
        } catch (ResponseStatusException ex) {
            sinDatos(model, ex, "tus necesidades");
            return "entidadBeneficiaria/necesidades";
        }
        model.addAttribute(
                "recurrentes", necesidades.stream().filter(NecesidadDTO::esRecurrente).toList());
        model.addAttribute(
                "extraordinarias", necesidades.stream().filter(n -> !n.esRecurrente()).toList());
        try {
            Map<String, List<SubcategoriaOpcionDTO>> subcategorias =
                    entidadRestClient.obtenerSubcategorias().stream()
                            .collect(
                                    Collectors.groupingBy(
                                            SubcategoriaOpcionDTO::categoria,
                                            TreeMap::new,
                                            Collectors.toList()));
            model.addAttribute("subcategoriasPorCategoria", subcategorias);
        } catch (ResponseStatusException ex) {
            // Sin catálogo no se puede dar de alta, pero la entidad igual puede ver y gestionar lo
            // que ya cargó.
            model.addAttribute("subcategoriasPorCategoria", Map.of());
            model.addAttribute("catalogoNoDisponible", true);
        }
        return "entidadBeneficiaria/necesidades";
    }

    /**
     * Si el backend no responde, la pantalla se muestra igual con el motivo en lugar de una página
     * de error, y sin los listados: un "todavía no cargaste nada" sería falso.
     */
    private void sinDatos(Model model, ResponseStatusException ex, String queNoCargo) {
        model.addAttribute("sinDatos", true);
        model.addAttribute(
                "error",
                ex.getStatusCode() == HttpStatus.NOT_FOUND
                        ? "Tu usuario no tiene una entidad beneficiaria asociada."
                        : "No pudimos cargar " + queNoCargo + ". Probá de nuevo en unos minutos.");
    }

    /**
     * El id viaja en la URL: antes de modificar se confirma que la necesidad sea de la entidad en
     * sesión.
     */
    private NecesidadDTO comprobarNecesidadPropia(Long necesidadId) {
        return entidadRestClient.obtenerNecesidades(entidadActual()).stream()
                .filter(necesidad -> necesidad.id().equals(necesidadId))
                .findFirst()
                .orElseThrow(
                        () ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "No encontramos esa necesidad entre las de tu organización."));
    }

    // ── Donaciones asignadas ──

    @GetMapping(DONACIONES)
    public String donacionesAsignadas(Model model) {
        model.addAttribute("maximoFotos", AlmacenFotosEntrega.MAXIMO_FOTOS);
        model.addAttribute("cssAdicional", CSS);
        try {
            DonacionesEntidadService.Listado listado = donacionesService.listar(entidadActual());
            model.addAttribute("donaciones", listado.donaciones());
            model.addAttribute("gruposDonaciones", listado.grupos());
            model.addAttribute("avisoLogistica", listado.aviso());
        } catch (ResponseStatusException ex) {
            model.addAttribute("donaciones", List.of());
            model.addAttribute("gruposDonaciones", List.of());
            sinDatos(model, ex, "tus donaciones");
        }
        return "entidadBeneficiaria/donaciones-asignadas";
    }

    @PostMapping("/entidad-beneficiaria/entregas/{entregaId}/confirmar")
    public String confirmarRecepcion(
            @PathVariable Long entregaId,
            @RequestParam(required = false) List<MultipartFile> fotos,
            RedirectAttributes flash) {
        try {
            var resultado = donacionesService.confirmarRecepcion(entidadActual(), entregaId, fotos);
            flash.addFlashAttribute(
                    "exito",
                    resultado.fotosPendientes()
                            ? "Recepción confirmada. No pudimos guardar las fotos: volvé a subirlas desde la donación."
                            : "Recepción confirmada. ¡Gracias por avisar!");
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute("error", ex.getReason());
        }
        return "redirect:" + DONACIONES;
    }

    @PostMapping("/entidad-beneficiaria/entregas/{entregaId}/no-recibida")
    public String reportarNoRecibida(
            @PathVariable Long entregaId,
            @RequestParam(required = false) String motivo,
            RedirectAttributes flash) {
        try {
            donacionesService.reportarNoRecibida(entidadActual(), entregaId, motivo);
            flash.addFlashAttribute(
                    "exito",
                    "Informamos que la entrega #"
                            + entregaId
                            + " no fue recibida. Un administrador la va a revisar.");
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute("error", ex.getReason());
        }
        return "redirect:" + DONACIONES;
    }

    @PostMapping("/entidad-beneficiaria/entregas/{entregaId}/fotos")
    public String agregarFotos(
            @PathVariable Long entregaId,
            @RequestParam(required = false) List<MultipartFile> fotos,
            RedirectAttributes flash) {
        try {
            donacionesService.agregarFotos(entidadActual(), entregaId, fotos);
            flash.addFlashAttribute("exito", "Fotos guardadas correctamente.");
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute("error", ex.getReason());
        }
        return "redirect:" + DONACIONES;
    }

    // ── Mapa de seguimiento ──

    @GetMapping("/entidad-beneficiaria/mapa-seguimiento")
    public String mapaSeguimiento(Model model) {
        SeguimientoMapaDTO seguimiento;
        try {
            seguimiento = seguimientoService.obtener(entidadActual(), true);
        } catch (ResponseStatusException ex) {
            seguimiento = SeguimientoMapaDTO.error(ex.getReason());
        }
        model.addAttribute("seguimiento", seguimiento);
        model.addAttribute("seguimientoJson", objectMapper.writeValueAsString(seguimiento));
        model.addAttribute(
                "eventos",
                seguimiento.historial() == null ? List.of() : seguimiento.historial().eventos());
        model.addAttribute("mapaSeguimiento", true);
        // El mapa comparte marcado y estilos con el del donante.
        model.addAttribute("cssAdicional", "donante.css");
        return "entidadBeneficiaria/mapa-seguimiento";
    }

    @GetMapping("/entidad-beneficiaria/mapa-seguimiento/datos")
    @ResponseBody
    public SeguimientoMapaDTO datosSeguimiento(
            @RequestParam(defaultValue = "true") boolean incluirEventos) {
        return seguimientoService.obtener(entidadActual(), incluirEventos);
    }

    @GetMapping("/entidad-beneficiaria/mapa-seguimiento/eventos")
    @ResponseBody
    public SeguimientoMapaDTO.PaginaHistorial historialSeguimiento(
            @RequestParam(required = false) String cursor) {
        return seguimientoService.obtenerEventos(entidadActual(), cursor);
    }

    // ── Notificaciones ──

    @GetMapping("/entidad-beneficiaria/notificaciones")
    public String notificaciones(Model model) {
        List<NotificacionDTO> notificaciones = List.of();
        try {
            notificaciones =
                    notificacionesRestClient.obtenerNotificacionesPorEntidad(entidadActual());
        } catch (ResponseStatusException ex) {
            sinDatos(model, ex, "tus notificaciones");
        }
        model.addAttribute("notificaciones", notificaciones);
        model.addAttribute("noLeidas", notificaciones.stream().filter(n -> !n.isLeida()).count());
        model.addAttribute("cssAdicional", CSS);
        return "entidadBeneficiaria/notificaciones";
    }

    @PostMapping("/entidad-beneficiaria/notificaciones/leidas")
    public String marcarTodasComoLeidas(RedirectAttributes flash) {
        try {
            notificacionesRestClient.marcarTodasComoLeidasPorEntidad(entidadActual());
        } catch (ResponseStatusException ex) {
            flash.addFlashAttribute(
                    "error",
                    "No pudimos marcar las notificaciones como leídas. Probá de nuevo en unos minutos.");
        }
        return "redirect:/entidad-beneficiaria/notificaciones";
    }

    /**
     * Id de la entidad beneficiaria del usuario autenticado. El id de la cuenta en autenticación no
     * es el id de la entidad, así que se resuelve contra donaciones; sin entidad asociada, las
     * pantallas muestran su estado "sin datos". Si donaciones no responde, se informa que no está
     * disponible.
     */
    private Long entidadActual() {
        Optional<Long> entidad;
        try {
            entidad = perfilActualService.entidadActualId();
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Donaciones no está disponible. Probá de nuevo en unos minutos.",
                    ex);
        }
        return entidad.orElseThrow(
                () ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Tu usuario no tiene una entidad beneficiaria asociada."));
    }
}
