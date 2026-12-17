package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.config.AltaUsuarioFilter;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DepositoGraphQl;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LecturaDepositoException;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteHumanoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminRepresentanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AsignacionDepositoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonacionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.AlmacenImagenes;
import ar.edu.utn.frba.ddsi.frontend.services.RegistroDonacionRechazadaException;
import ar.edu.utn.frba.ddsi.frontend.services.RegistroDonacionService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoAdminService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Logger log = LoggerFactory.getLogger(AdminController.class);

    /** Se muestra cuando el alta del perfil en donaciones falla y hay que volver atrás. */
    private static final String MENSAJE_PERFIL_FALLIDO =
            "No se pudo registrar el donante. Intentá nuevamente en unos minutos.";

    private final DonacionesRestClient donacionesRestClient;
    private final AuthRestClient authRestClient;
    private final LogisticaRestClient logisticaRestClient;
    private final IncentivosRestClient incentivosRestClient;
    private final SeguimientoAdminService seguimientoService;
    private final ObjectMapper objectMapper;
    private final String passwordInicial;
    private final AlmacenImagenes imagenes;
    private final RegistroDonacionService registroDonacion;

    public AdminController(
            DonacionesRestClient donacionesRestClient,
            AuthRestClient authRestClient,
            LogisticaRestClient logisticaRestClient,
            IncentivosRestClient incentivosRestClient,
            SeguimientoAdminService seguimientoService,
            ObjectMapper objectMapper,
            @Value("${app.usuarios.password-inicial}") String passwordInicial,
            AlmacenImagenes imagenes,
            RegistroDonacionService registroDonacion) {
        this.donacionesRestClient = donacionesRestClient;
        this.authRestClient = authRestClient;
        this.logisticaRestClient = logisticaRestClient;
        this.incentivosRestClient = incentivosRestClient;
        this.seguimientoService = seguimientoService;
        this.objectMapper = objectMapper;
        this.passwordInicial = passwordInicial;
        this.imagenes = imagenes;
        this.registroDonacion = registroDonacion;
    }

    @GetMapping("/ingresos")
    public String redirigirIngresos() {
        return "redirect:/admin/ingresos/donante";
    }

    @GetMapping("/ingresos/donante")
    public String mostrarRegistroDonante(Model model) {
        cargarOpcionesDonante(model, "humano");
        return "admin/ingresos-donante";
    }

    @PostMapping("/ingresos/donante")
    public String registrarDonanteHumano(
            @Valid @ModelAttribute("nuevoDonante") AdminDonanteHumanoFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            cargarOpcionesDonante(model, "humano");
            return "admin/ingresos-donante";
        }

        Long usuarioAuthId;
        try {
            usuarioAuthId =
                    authRestClient.registrar(
                            form.getEmail().trim(), passwordInicial, RolUsuario.DONANTE_HUMANO);
        } catch (AuthIntegrationException e) {
            AltaUsuarioFilter.registrarFallo(e);
            if (!(e.getCause()
                    instanceof org.springframework.web.client.HttpClientErrorException)) {
                log.warn("No se pudo crear la cuenta en autenticación", e);
            }
            return mostrarFormularioConError(model, "humano", e.getMessage());
        }

        try {
            donacionesRestClient.crearDonanteHumano(form, usuarioAuthId);
        } catch (RestClientException e) {
            AltaUsuarioFilter.registrarFallo(e);
            revertirAlta(usuarioAuthId, e);
            return mostrarFormularioConError(model, "humano", MENSAJE_PERFIL_FALLIDO);
        }

        redirectAttributes.addFlashAttribute("mensajeExito", "Donante registrado correctamente");
        redirectAttributes.addFlashAttribute("emailTitular", form.getEmail().trim());
        redirectAttributes.addFlashAttribute("contrasenaTemporal", passwordInicial);
        return "redirect:/admin/ingresos/donante";
    }

    @PostMapping("/ingresos/donante/juridico")
    public String registrarDonanteJuridico(
            @Valid @ModelAttribute("nuevoDonanteJuridico") AdminDonanteJuridicoFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            cargarOpcionesDonante(model, "juridico");
            return "admin/ingresos-donante";
        }

        String emailRepresentante = emailDeRepresentantes(form.getRepresentantes());
        if (emailRepresentante == null) {
            return mostrarFormularioConError(
                    model,
                    "juridico",
                    "Al menos un representante debe tener un correo electrónico para la cuenta");
        }

        Long usuarioAuthId;
        try {
            usuarioAuthId =
                    authRestClient.registrar(
                            emailRepresentante,
                            passwordInicial,
                            RolUsuario.REPRESENTANTE_DONANTE_JURIDICO);
        } catch (AuthIntegrationException e) {
            AltaUsuarioFilter.registrarFallo(e);
            if (!(e.getCause()
                    instanceof org.springframework.web.client.HttpClientErrorException)) {
                log.warn("No se pudo crear la cuenta en autenticación", e);
            }
            return mostrarFormularioConError(model, "juridico", e.getMessage());
        }

        try {
            donacionesRestClient.crearDonanteJuridico(form, emailRepresentante, usuarioAuthId);
        } catch (RestClientException e) {
            AltaUsuarioFilter.registrarFallo(e);
            revertirAlta(usuarioAuthId, e);
            return mostrarFormularioConError(model, "juridico", MENSAJE_PERFIL_FALLIDO);
        }

        redirectAttributes.addFlashAttribute(
                "mensajeExito", "Donante jurídico registrado correctamente.");
        redirectAttributes.addFlashAttribute("emailTitular", emailRepresentante);
        redirectAttributes.addFlashAttribute("contrasenaTemporal", passwordInicial);
        return "redirect:/admin/ingresos/donante";
    }

    /**
     * Vuelve al formulario con un error de integración (correo duplicado, servicio caído). El error
     * va como atributo de modelo y no como error global del BindingResult porque la pantalla tiene
     * los dos formularios (humano y jurídico) fuera de cualquier {@code th:object}, que es donde
     * Thymeleaf puede leer los errores globales.
     */
    private String mostrarFormularioConError(Model model, String tipo, String mensaje) {
        cargarOpcionesDonante(model, tipo);
        model.addAttribute("mensajeError", mensaje);
        return "admin/ingresos-donante";
    }

    /**
     * El alta del perfil en donaciones no llegó a procesarse: se da de baja la cuenta recién creada
     * en autenticación para no dejar una cuenta sin perfil. Es best-effort, porque si la baja falla
     * la cuenta queda PENDIENTE y el scheduler de autenticación la elimina.
     */
    private void revertirAlta(Long usuarioAuthId, RestClientException causa) {
        log.warn(
                "Falló el alta del perfil; se revierte la cuenta: usuarioAuthId={}",
                usuarioAuthId,
                causa);
        authRestClient.darDeBaja(usuarioAuthId);
    }

    /**
     * La cuenta de un donante jurídico pertenece a un representante y no a la organización, así que
     * se usa el correo del primer representante que declare uno, igual que en el registro público.
     */
    private String emailDeRepresentantes(List<AdminRepresentanteFormDTO> representantes) {
        if (representantes == null) {
            return null;
        }
        for (AdminRepresentanteFormDTO representante : representantes) {
            if (representante.getEmail() != null && !representante.getEmail().isBlank()) {
                return representante.getEmail().trim();
            }
        }
        return null;
    }

    @PostMapping("/ingresos/donante/importar-csv")
    public String importarDonantesCsv(
            @RequestParam("archivo") MultipartFile archivo, RedirectAttributes redirectAttributes) {
        String nombre = archivo.getOriginalFilename();
        if (archivo.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "Seleccioná un archivo CSV para importar.");
        } else if (nombre == null || !nombre.toLowerCase().endsWith(".csv")) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "El archivo tiene que tener formato .csv.");
        } else {
            try {
                var resultado = donacionesRestClient.importarDonantesCsv(archivo);
                return "redirect:/admin/ingresos/importaciones/" + resultado.importacionId();
            } catch (RestClientResponseException e) {
                redirectAttributes.addFlashAttribute(
                        "mensajeError", "No se pudo importar el archivo. " + mensajeDe(e));
            } catch (RestClientException e) {
                redirectAttributes.addFlashAttribute(
                        "mensajeError",
                        "No se pudo importar el archivo. Intentá de nuevo en unos minutos.");
            }
        }
        return "redirect:/admin/ingresos/importaciones";
    }

    private String mensajeDe(RestClientResponseException e) {
        try {
            String mensaje =
                    objectMapper.readTree(e.getResponseBodyAsString()).path("message").asString("");
            if (!mensaje.isBlank()) {
                return mensaje;
            }
        } catch (RuntimeException ignored) {
        }
        return "error " + e.getStatusCode().value();
    }

    // panel del form inicial
    private void cargarOpcionesDonante(Model model, String tipoInicial) {
        model.asMap().putIfAbsent("nuevoDonante", new AdminDonanteHumanoFormDTO());
        model.asMap().putIfAbsent("nuevoDonanteJuridico", new AdminDonanteJuridicoFormDTO());

        model.addAttribute("tipoDonanteInicial", tipoInicial);
        model.addAttribute("cssAdicional", "admin.css");
        model.addAttribute("jsAuth", true);
        model.addAttribute("jsAdicional", "ingresos-donante.js");
    }

    @GetMapping("/ingresos/donacion")
    public String mostrarRegistroDonacion(Model model) {
        model.addAttribute("nuevaDonacion", new RegistroDonacionFormDTO());
        cargarOpcionesDonacion(model, donacionesRestClient.obtenerSubcategorias());
        return "admin/ingresos-donacion";
    }

    @PostMapping("/ingresos/donacion")
    public String registrarDonacion(
            @Valid @ModelAttribute("nuevaDonacion") RegistroDonacionFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        List<SubcategoriaDTO> subcategorias = donacionesRestClient.obtenerSubcategorias();
        if (form.getBienes() != null) {
            for (int i = 0; i < form.getBienes().size(); i++) {
                try {
                    imagenes.validar(form.getBienes().get(i).getArchivoFoto());
                } catch (ResponseStatusException ex) {
                    result.rejectValue(
                            "bienes[" + i + "].archivoFoto", "foto.invalida", ex.getReason());
                }
            }
        }
        if (result.hasErrors()) {
            model.addAttribute(
                    "avisoArchivos",
                    "Volvé a seleccionar las fotos antes de enviar el formulario.");
            cargarOpcionesDonacion(model, subcategorias);
            return "admin/ingresos-donacion";
        }
        try {
            registroDonacion.registrar(form, subcategorias);
        } catch (ResponseStatusException ex) {
            if (ex instanceof RegistroDonacionRechazadaException rechazo
                    && !rechazo.getErroresCampos().isEmpty()) {
                rechazo.getErroresCampos()
                        .forEach(
                                (campo, mensaje) -> {
                                    if (esCampoDonacion(campo, form)) {
                                        result.rejectValue(campo, "registro.rechazado", mensaje);
                                    } else {
                                        result.reject("registro.fallido", mensaje);
                                    }
                                });
            } else {
                result.reject("registro.fallido", ex.getReason());
            }
            model.addAttribute(
                    "avisoArchivos",
                    "Volvé a seleccionar las fotos antes de enviar el formulario.");
            cargarOpcionesDonacion(model, subcategorias);
            return "admin/ingresos-donacion";
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Donación registrada correctamente.");
        return "redirect:/admin/ingresos/donacion";
    }

    private boolean esCampoDonacion(String campo, RegistroDonacionFormDTO form) {
        if (List.of("donanteId", "descripcion", "bienes").contains(campo)) return true;
        if (form.getBienes() == null) return false;
        // Solo se aceptan propiedades visibles e índices que pertenecen al formulario enviado.
        for (int i = 0; i < form.getBienes().size(); i++) {
            for (String propiedad :
                    List.of(
                            "nombre",
                            "descripcion",
                            "subCategoriaId",
                            "cantidad",
                            "pesoKg",
                            "volumenM3",
                            "fechaVencimiento",
                            "usado")) {
                if (campo.equals("bienes[" + i + "]." + propiedad)) return true;
            }
        }
        return false;
    }

    @GetMapping("/ingresos/donantes/buscar")
    @ResponseBody
    public List<DonacionesRestClient.DonanteResumen> buscarDonantes(@RequestParam String q) {
        if (q.isBlank()) {
            return List.of();
        }
        return donacionesRestClient.buscarDonantes(q);
    }

    private void cargarOpcionesDonacion(Model model, List<SubcategoriaDTO> subcategorias) {
        model.addAttribute("subcategorias", subcategorias);
        model.addAttribute("cssAdicional", "admin.css");
        model.addAttribute("jsAuth", true);
        model.addAttribute("jsAdicional", "ingresos-donacion.js");
    }

    @GetMapping("/deposito")
    public String mostrarGestionDeposito(
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd/MM/yyyy")
                    LocalDate fechaVencimiento,
            @RequestParam(required = false) String despuesDe,
            Model model,
            HttpServletResponse response) {
        try {
            estado = DepositoGraphQl.normalizarEstado(estado);
            DepositoGraphQl.validarCursor(despuesDe);
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Filtros o cursor inválidos");
        }
        model.addAttribute("filtroEstado", estado);
        model.addAttribute("filtroFecha", fechaVencimiento);
        model.addAttribute("cssAdicional", "admin.css");
        try {
            var pagina =
                    donacionesRestClient.obtenerDonacionesEnDeposito(
                            estado, fechaVencimiento, despuesDe);
            model.addAttribute("donaciones", pagina.items());
            if (pagina.haySiguiente()) {
                var enlace = UriComponentsBuilder.fromPath("/admin/deposito");
                if (estado != null) enlace.queryParam("estado", estado);
                if (fechaVencimiento != null)
                    enlace.queryParam(
                            "fechaVencimiento",
                            fechaVencimiento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
                model.addAttribute(
                        "urlSiguiente",
                        enlace.queryParam("despuesDe", pagina.siguienteCursor())
                                .build()
                                .encode()
                                .toUriString());
            }
        } catch (LecturaDepositoException ex) {
            log.warn("No se pudo leer la respuesta GraphQL del depósito");
            response.setStatus(HttpServletResponse.SC_BAD_GATEWAY);
            model.addAttribute("donaciones", List.of());
            model.addAttribute(
                    "errorLectura",
                    "No se pudo cargar el listado de donaciones. Intentá nuevamente.");
        }
        return "admin/gestion-deposito";
    }

    @PostMapping("/deposito/{id}/destacada")
    public String actualizarDestacada(
            @PathVariable Long id,
            @RequestParam boolean esDestacada,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd/MM/yyyy")
                    LocalDate fechaVencimiento,
            RedirectAttributes redirectAttributes) {
        try {
            donacionesRestClient.actualizarDestacada(id, esDestacada);
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    esDestacada
                            ? "La donación fue destacada."
                            : "Se quitó la donación de las destacadas.");
        } catch (RestClientException ex) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError",
                    "No se pudo actualizar la selección. Verificá que la donación esté entregada, tenga entidad y corresponda a los últimos 30 días.");
        }
        return volverAlDeposito(estado, fechaVencimiento, redirectAttributes);
    }

    private String volverAlDeposito(
            String estado, LocalDate fechaVencimiento, RedirectAttributes redirectAttributes) {
        if (estado != null && !estado.isBlank()) redirectAttributes.addAttribute("estado", estado);
        if (fechaVencimiento != null)
            redirectAttributes.addAttribute(
                    "fechaVencimiento",
                    fechaVencimiento.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        return "redirect:/admin/deposito";
    }

    @PostMapping("/deposito/{id}/vencida")
    public String marcarComoVencida(
            @PathVariable Long id,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd/MM/yyyy")
                    LocalDate fechaVencimiento,
            RedirectAttributes redirectAttributes) {
        donacionesRestClient.marcarComoVencida(id);
        redirectAttributes.addFlashAttribute(
                "mensajeExito", "La donación fue marcada como vencida.");
        return volverAlDeposito(estado, fechaVencimiento, redirectAttributes);
    }

    @PostMapping("/deposito/{id}/restaurar")
    public String restaurarDonacion(
            @PathVariable Long id,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd/MM/yyyy")
                    LocalDate fechaVencimiento,
            RedirectAttributes redirectAttributes) {
        donacionesRestClient.restaurarDonacion(id);
        redirectAttributes.addFlashAttribute(
                "mensajeExito", "La donación fue restaurada a su estado anterior.");
        return volverAlDeposito(estado, fechaVencimiento, redirectAttributes);
    }

    @PostMapping("/deposito/{id}/asignacion")
    public String asignarDonacion(
            @PathVariable Long id,
            @Valid @ModelAttribute AsignacionDepositoFormDTO form,
            BindingResult result,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) @DateTimeFormat(pattern = "dd/MM/yyyy")
                    LocalDate fechaVencimiento,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "Elegí una entidad para asignar la donación.");
            return volverAlDeposito(estado, fechaVencimiento, redirectAttributes);
        }
        donacionesRestClient.asignarDonacion(id, form);
        redirectAttributes.addFlashAttribute("mensajeExito", "Donación asignada correctamente.");
        return volverAlDeposito(estado, fechaVencimiento, redirectAttributes);
    }

    @GetMapping("/logistica")
    public String mostrarLogistica(Model model) {
        List<CamionDTO> flota = List.of();
        SeguimientoMapaDTO seguimiento;
        try {
            flota = logisticaRestClient.obtenerCamiones();
            seguimiento = seguimientoService.obtener(flota);
        } catch (RuntimeException ex) {
            seguimiento =
                    SeguimientoMapaDTO.error("No se pudo consultar el seguimiento de la flota.");
        }
        model.addAttribute("camiones", flota);
        try {
            model.addAttribute("entregasPorCamion", logisticaRestClient.obtenerEntregasPorCamion());
            model.addAttribute("entregasDisponibles", true);
        } catch (RestClientException ex) {
            model.addAttribute("entregasPorCamion", java.util.Map.of());
            model.addAttribute("entregasDisponibles", false);
        }
        model.addAttribute("seguimiento", seguimiento);
        model.addAttribute("seguimientoJson", objectMapper.writeValueAsString(seguimiento));
        model.addAttribute("mapaSeguimiento", true);
        model.addAttribute("cssAdicional", "admin.css");
        return "admin/logistica";
    }

    @PostMapping("/logistica/planificar")
    public String planificarLogistica(RedirectAttributes redirectAttributes) {
        try {
            logisticaRestClient.planificarDiaSiguiente();
            redirectAttributes.addFlashAttribute(
                    "mensajeExito",
                    "Planificación solicitada. Las rutas se actualizarán al recibir la respuesta.");
        } catch (RestClientException ex) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "No se pudo solicitar la planificación logística.");
        }
        return "redirect:/admin/logistica";
    }

    @PostMapping("/logistica/{id}/iniciar-ruta")
    public String iniciarRuta(@PathVariable String id, RedirectAttributes redirectAttributes) {
        try {
            logisticaRestClient.iniciarRuta(id);
            redirectAttributes.addFlashAttribute(
                    "mensajeExito", "Ruta iniciada. Las donaciones ya están en traslado.");
        } catch (RestClientException ex) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "No se pudo iniciar la ruta del camión.");
        }
        return "redirect:/admin/logistica";
    }

    @PostMapping("/logistica/{id}/finalizar-ruta")
    public String finalizarRuta(@PathVariable String id, RedirectAttributes redirectAttributes) {
        try {
            logisticaRestClient.finalizarRuta(id);
            redirectAttributes.addFlashAttribute(
                    "mensajeExito", "Ruta finalizada. El camión quedó disponible.");
        } catch (RestClientException ex) {
            redirectAttributes.addFlashAttribute(
                    "mensajeError", "No se pudo finalizar la ruta del camión.");
        }
        return "redirect:/admin/logistica";
    }

    @GetMapping("/logistica/mapa/datos")
    @ResponseBody
    public SeguimientoMapaDTO datosSeguimiento() {
        return seguimientoService.obtener();
    }

    @PostMapping("/logistica/{id}/eliminar")
    public String eliminarCamion(@PathVariable String id, RedirectAttributes redirectAttributes) {
        logisticaRestClient.eliminarCamion(id);
        redirectAttributes.addFlashAttribute("mensajeExito", "Camión eliminado correctamente.");
        return "redirect:/admin/logistica";
    }

    @GetMapping("/logistica/{id}/administrar")
    public String mostrarAdministrarCamion(@PathVariable String id, Model model) {
        CamionDTO camion = logisticaRestClient.obtenerCamion(id);
        model.addAttribute("camionId", id);
        model.addAttribute(
                "camionForm",
                new CamionFormDTO(
                        camion.patente(),
                        camion.volumen(),
                        camion.altura(),
                        camion.capacidadCarga(),
                        camion.choferId()));
        model.addAttribute("cssAdicional", "admin.css");
        return "admin/administrar-camion";
    }

    @PostMapping("/logistica/{id}/administrar")
    public String administrarCamion(
            @PathVariable String id,
            @Valid @ModelAttribute("camionForm") CamionFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("camionId", id);
            model.addAttribute("cssAdicional", "admin.css");
            return "admin/administrar-camion";
        }
        logisticaRestClient.actualizarCamion(id, form);
        redirectAttributes.addFlashAttribute("mensajeExito", "Camión actualizado correctamente.");
        return "redirect:/admin/logistica";
    }

    @GetMapping("/logistica/nuevo")
    public String mostrarNuevoCamion(Model model) {
        model.addAttribute("camionForm", new CamionFormDTO());
        model.addAttribute("cssAdicional", "admin.css");
        return "admin/administrar-camion";
    }

    @PostMapping("/logistica/nuevo")
    public String registrarCamion(
            @Valid @ModelAttribute("camionForm") CamionFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("cssAdicional", "admin.css");
            return "admin/administrar-camion";
        }
        logisticaRestClient.crearCamion(form);
        redirectAttributes.addFlashAttribute("mensajeExito", "Camión registrado correctamente.");
        return "redirect:/admin/logistica";
    }

    @GetMapping("/ranking")
    public String mostrarRanking(@RequestParam(required = false) String periodo, Model model) {
        YearMonth periodoActual = YearMonth.now();
        YearMonth periodoSeleccionado =
                (periodo != null) ? YearMonth.parse(periodo) : periodoActual;

        model.addAttribute(
                "rankingActual", incentivosRestClient.obtenerRankingMensual(periodoActual));
        model.addAttribute("periodoActual", periodoActual);
        model.addAttribute(
                "historial", incentivosRestClient.obtenerRankingMensual(periodoSeleccionado));
        model.addAttribute("periodoSeleccionado", periodoSeleccionado);
        model.addAttribute(
                "periodosDisponibles", incentivosRestClient.obtenerPeriodosDisponibles());
        model.addAttribute("cssAdicional", "admin.css");
        return "admin/ranking";
    }
}
