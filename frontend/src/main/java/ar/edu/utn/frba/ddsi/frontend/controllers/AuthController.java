package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.config.AltaUsuarioFilter;
import ar.edu.utn.frba.ddsi.frontend.config.RutasPorRol;
import ar.edu.utn.frba.ddsi.frontend.config.SecurityContextUtils;
import ar.edu.utn.frba.ddsi.frontend.config.SessionConstants;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.menu.SidebarMenuProvider;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.LoginFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RecuperarContraseniaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroEntidadBeneficiariaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RepresentanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.ResetearContraseniaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.MotivoAcceso;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final String ATRIBUTO_FORM = "form";
    private static final String MENSAJE_EXITO_REGISTRO =
            "¡Tu cuenta fue creada con éxito! Ingresá con tu correo y contraseña.";
    private static final String MENSAJE_PERFIL_FALLIDO =
            "No pudimos completar tu registro con los datos ingresados. "
                    + "Revisalos e intentá de nuevo.";

    private final AuthRestClient authRestClient;
    private final DonacionesRestClient donacionesRestClient;
    private final EntidadesBeneficiariasRestClient entidadesBeneficiariasRestClient;
    private final SidebarMenuProvider sidebarMenuProvider;

    public AuthController(
            AuthRestClient authRestClient,
            DonacionesRestClient donacionesRestClient,
            EntidadesBeneficiariasRestClient entidadesBeneficiariasRestClient,
            SidebarMenuProvider sidebarMenuProvider) {
        this.authRestClient = authRestClient;
        this.donacionesRestClient = donacionesRestClient;
        this.entidadesBeneficiariasRestClient = entidadesBeneficiariasRestClient;
        this.sidebarMenuProvider = sidebarMenuProvider;
    }

    // ---------- Login ----------

    @GetMapping("/login")
    public String mostrarLogin(
            Model model,
            @RequestParam(required = false) String motivo,
            @RequestParam(required = false) String redirect) {
        model.addAttribute(ATRIBUTO_FORM, new LoginFormDTO());
        model.addAttribute("motivo", MotivoAcceso.desde(motivo));
        model.addAttribute("redirect", esRutaLocal(redirect) ? redirect : null);
        return "auth/login";
    }

    @PostMapping("/login")
    public String iniciarSesion(
            @Valid @ModelAttribute(ATRIBUTO_FORM) LoginFormDTO form,
            BindingResult result,
            Model model,
            HttpServletRequest request,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            conservarDestino(model, request);
            return "auth/login";
        }

        AuthResponseDTO authResponse;
        try {
            authResponse = authRestClient.iniciarSesion(form);
        } catch (AuthIntegrationException e) {
            registrarFalloAutenticacion(e);
            result.reject("loginFailed", e.getMessage());
            conservarDestino(model, request);
            return "auth/login";
        }
        if (authResponse == null || authResponse.usuario() == null) {
            result.reject(
                    "loginFailed",
                    "No se pudo iniciar sesión. Intentá nuevamente en unos minutos.");
            conservarDestino(model, request);
            return "auth/login";
        }
        UsuarioDTO usuario = authResponse.usuario();
        session.setAttribute(SessionConstants.ACCESS_TOKEN, authResponse.accessToken());
        session.setAttribute(SessionConstants.REFRESH_TOKEN, authResponse.refreshToken());
        session.setAttribute(SessionConstants.USUARIO, usuario);
        if (authResponse.expiresIn() != null) {
            session.setAttribute(SessionConstants.EXPIRES_IN, authResponse.expiresIn());
        }
        SecurityContextUtils.saveAuthentication(request, session, usuario);
        return "redirect:" + destinoPostLogin(request.getParameter("redirect"), usuario.rol());
    }

    // ---------- Recuperación de contraseña ----------

    private static final String MENSAJE_EXITO_RECUPERACION =
            "Si el correo está registrado, te enviamos un enlace para recuperar tu contraseña.";

    @GetMapping("/recuperar-contrasenia")
    public String mostrarRecuperacion(Model model) {
        model.addAttribute(ATRIBUTO_FORM, new RecuperarContraseniaFormDTO());
        return "auth/recuperar-contrasenia";
    }

    @PostMapping("/recuperar-contrasenia")
    public String recuperarContrasenia(
            @Valid @ModelAttribute(ATRIBUTO_FORM) RecuperarContraseniaFormDTO form,
            BindingResult result,
            RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "auth/recuperar-contrasenia";
        }

        try {
            authRestClient.iniciarRecuperacion(form);
        } catch (AuthIntegrationException e) {
            registrarFalloAutenticacion(e);
            result.reject("recuperacionFailed", e.getMessage());
            return "auth/recuperar-contrasenia";
        }
        redirectAttributes.addFlashAttribute("mensajeExito", MENSAJE_EXITO_RECUPERACION);
        return "redirect:/login";
    }

    @GetMapping("/resetear-contrasenia")
    public String mostrarResetearContrasenia(
            @RequestParam(required = false) String token, Model model) {
        ResetearContraseniaFormDTO form = new ResetearContraseniaFormDTO();
        if (token != null) {
            form.setToken(token);
        }
        model.addAttribute(ATRIBUTO_FORM, form);
        return "auth/resetear-contrasenia";
    }

    @PostMapping("/resetear-contrasenia")
    public String resetearContrasenia(
            @Valid @ModelAttribute(ATRIBUTO_FORM) ResetearContraseniaFormDTO form,
            BindingResult result) {
        if (result.hasErrors()) {
            return "auth/resetear-contrasenia";
        }
        if (form.getPassword() != null && !form.getPassword().equals(form.getConfirmPassword())) {
            result.rejectValue(
                    "confirmPassword", "PasswordMismatch", "Las contraseñas no coinciden");
            return "auth/resetear-contrasenia";
        }
        result.reject(
                "resetNoImplementado",
                "El restablecimiento de contraseña todavía no está disponible. "
                        + "Estamos trabajando en ello.");
        return "auth/resetear-contrasenia";
    }

    // ---------- Selector de registro ----------

    @GetMapping("/registro")
    public String mostrarSelectorRegistro() {
        return "auth/registro-selector";
    }

    // ---------- Registro de donante humano ----------

    @GetMapping("/registro/donante-humano")
    public String mostrarRegistroDonanteHumano(Model model) {
        if (!model.containsAttribute(ATRIBUTO_FORM)) {
            model.addAttribute(ATRIBUTO_FORM, new RegistroDonanteFormDTO());
        }
        cargarOpcionesComunes(model);
        return "auth/registro-donante-humano";
    }

    @PostMapping("/registro/donante-humano")
    public String registrarDonanteHumano(
            @Valid @ModelAttribute(ATRIBUTO_FORM) RegistroDonanteFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        validarCoincidenciaContrasenias(
                form.getContrasenia(), form.getConfirmarContrasenia(), result);
        if (result.hasErrors()) {
            cargarOpcionesComunes(model);
            return "auth/registro-donante-humano";
        }

        Long usuarioAuthId;
        try {
            usuarioAuthId =
                    authRestClient.registrar(
                            form.getEmail(), form.getContrasenia(), RolUsuario.DONANTE_HUMANO);
        } catch (AuthIntegrationException e) {
            AltaUsuarioFilter.registrarFallo(e);
            registrarFalloAutenticacion(e);
            result.reject("registroFailed", e.getMessage());
            cargarOpcionesComunes(model);
            return "auth/registro-donante-humano";
        }

        try {
            donacionesRestClient.crearDonanteHumanoDesdeRegistro(form, usuarioAuthId);
        } catch (RestClientException e) {
            AltaUsuarioFilter.registrarFallo(e);
            rechazarRegistroPorPerfilFallido(result, usuarioAuthId, e);
            cargarOpcionesComunes(model);
            return "auth/registro-donante-humano";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", MENSAJE_EXITO_REGISTRO);
        return "redirect:/login";
    }

    // ---------- Registro de donante jurídico ----------

    @GetMapping("/registro/donante-juridico")
    public String mostrarRegistroDonanteJuridico(Model model) {
        if (!model.containsAttribute(ATRIBUTO_FORM)) {
            model.addAttribute(ATRIBUTO_FORM, new RegistroDonanteJuridicoFormDTO());
        }
        cargarOpcionesComunes(model);
        cargarOpcionesJuridico(model);
        return "auth/registro-donante-juridico";
    }

    @PostMapping("/registro/donante-juridico")
    public String registrarDonanteJuridico(
            @Valid @ModelAttribute(ATRIBUTO_FORM) RegistroDonanteJuridicoFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        validarCoincidenciaContrasenias(
                form.getContrasenia(), form.getConfirmarContrasenia(), result);
        validarRepresentantes(form.getRepresentantes(), result);
        if (result.hasErrors()) {
            cargarOpcionesComunes(model);
            cargarOpcionesJuridico(model);
            return "auth/registro-donante-juridico";
        }

        String emailRepresentante = emailDeRepresentantes(form.getRepresentantes());
        if (emailRepresentante == null) {
            result.reject(
                    "registroFailed", "Al menos un representante debe tener un correo electrónico");
            cargarOpcionesComunes(model);
            cargarOpcionesJuridico(model);
            return "auth/registro-donante-juridico";
        }

        Long usuarioAuthId;
        try {
            usuarioAuthId =
                    authRestClient.registrar(
                            emailRepresentante,
                            form.getContrasenia(),
                            RolUsuario.REPRESENTANTE_DONANTE_JURIDICO);
        } catch (AuthIntegrationException e) {
            AltaUsuarioFilter.registrarFallo(e);
            registrarFalloAutenticacion(e);
            result.reject("registroFailed", e.getMessage());
            cargarOpcionesComunes(model);
            cargarOpcionesJuridico(model);
            return "auth/registro-donante-juridico";
        }

        try {
            donacionesRestClient.crearDonanteJuridicoDesdeRegistro(
                    form, emailRepresentante, usuarioAuthId);
        } catch (RestClientException e) {
            AltaUsuarioFilter.registrarFallo(e);
            rechazarRegistroPorPerfilFallido(result, usuarioAuthId, e);
            cargarOpcionesComunes(model);
            cargarOpcionesJuridico(model);
            return "auth/registro-donante-juridico";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", MENSAJE_EXITO_REGISTRO);
        return "redirect:/login";
    }

    // ---------- Registro de entidad beneficiaria ----------

    @GetMapping("/registro/entidad-beneficiaria")
    public String mostrarRegistroEntidadBeneficiaria(Model model) {
        if (!model.containsAttribute(ATRIBUTO_FORM)) {
            model.addAttribute(ATRIBUTO_FORM, new RegistroEntidadBeneficiariaFormDTO());
        }
        cargarOpcionesComunes(model);
        cargarOpcionesEntidad(model);
        return "auth/registro-entidad-beneficiaria";
    }

    @PostMapping("/registro/entidad-beneficiaria")
    public String registrarEntidadBeneficiaria(
            @Valid @ModelAttribute(ATRIBUTO_FORM) RegistroEntidadBeneficiariaFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        validarCoincidenciaContrasenias(
                form.getContrasenia(), form.getConfirmarContrasenia(), result);
        validarRepresentantes(form.getRepresentantes(), result);
        if (result.hasErrors()) {
            cargarOpcionesComunes(model);
            cargarOpcionesEntidad(model);
            return "auth/registro-entidad-beneficiaria";
        }

        Long usuarioAuthId;
        try {
            usuarioAuthId =
                    authRestClient.registrar(
                            form.getEmail(),
                            form.getContrasenia(),
                            RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA);
        } catch (AuthIntegrationException e) {
            AltaUsuarioFilter.registrarFallo(e);
            registrarFalloAutenticacion(e);
            result.reject("registroFailed", e.getMessage());
            cargarOpcionesComunes(model);
            cargarOpcionesEntidad(model);
            return "auth/registro-entidad-beneficiaria";
        }

        try {
            entidadesBeneficiariasRestClient.crearEntidadBeneficiariaDesdeRegistro(
                    form, usuarioAuthId);
        } catch (RestClientException e) {
            AltaUsuarioFilter.registrarFallo(e);
            rechazarRegistroPorPerfilFallido(result, usuarioAuthId, e);
            cargarOpcionesComunes(model);
            cargarOpcionesEntidad(model);
            return "auth/registro-entidad-beneficiaria";
        }

        redirectAttributes.addFlashAttribute("mensajeExito", MENSAJE_EXITO_REGISTRO);
        return "redirect:/login";
    }

    // ---------- Helpers ----------

    /**
     * A dónde va el usuario después de loguearse. Sólo puede ser una ruta local de su propio
     * namespace: una URL externa o la sección de otro rol lo mandan a su pantalla de inicio.
     */
    private String destinoPostLogin(String redirect, RolUsuario rol) {
        if (esRutaLocal(redirect) && RutasPorRol.permitido(rol, redirect)) {
            return redirect;
        }
        return sidebarMenuProvider.homePorRol(rol);
    }

    /**
     * Un destino de redirección sólo puede ser local: si no, un atacante podría mandar al usuario a
     * un sitio externo después de que se loguee.
     */
    private boolean esRutaLocal(String ruta) {
        return ruta != null
                && !ruta.isBlank()
                && ruta.startsWith("/")
                && !ruta.startsWith("//")
                && !ruta.startsWith("/\\")
                && !ruta.contains("://");
    }

    /** Si el login falla, el destino se conserva para que el reintento devuelva al mismo lugar. */
    private void conservarDestino(Model model, HttpServletRequest request) {
        String redirect = request.getParameter("redirect");
        if (esRutaLocal(redirect)) {
            model.addAttribute("redirect", redirect);
        }
    }

    /**
     * El alta en donaciones no llegó a procesarse: se da de baja la cuenta recién creada en
     * autenticación (best-effort) para no dejar una cuenta sin perfil, y el usuario vuelve al
     * formulario con el error.
     */
    private void rechazarRegistroPorPerfilFallido(
            BindingResult result, Long usuarioAuthId, RestClientException causa) {
        log.warn(
                "Falló el alta del perfil; se revierte la cuenta: usuarioAuthId={}",
                usuarioAuthId,
                causa);
        authRestClient.darDeBaja(usuarioAuthId);
        result.reject("registroFailed", MENSAJE_PERFIL_FALLIDO);
    }

    private void validarCoincidenciaContrasenias(
            String contrasenia, String confirmacion, BindingResult result) {
        if (contrasenia != null && !contrasenia.equals(confirmacion)) {
            result.rejectValue(
                    "confirmarContrasenia", "PasswordMismatch", "Las contraseñas no coinciden");
        }
    }

    private void validarRepresentantes(
            List<RepresentanteFormDTO> representantes, BindingResult result) {
        if (representantes == null) {
            return;
        }
        for (int i = 0; i < representantes.size(); i++) {
            if (!representantes.get(i).tieneAlgunMedio()) {
                result.rejectValue(
                        "representantes[" + i + "].email",
                        "MedioContactoRequerido",
                        "Agregá un correo o un teléfono para el representante");
            }
        }
    }

    /**
     * El servicio de autenticación necesita un correo para crear la cuenta y el formulario de
     * donante jurídico no tiene un email propio, así que se usa el del primer representante que
     * declare uno.
     */
    private String emailDeRepresentantes(List<RepresentanteFormDTO> representantes) {
        if (representantes == null) {
            return null;
        }
        for (RepresentanteFormDTO representante : representantes) {
            if (representante.getEmail() != null && !representante.getEmail().isBlank()) {
                return representante.getEmail().trim();
            }
        }
        return null;
    }

    private void cargarOpcionesComunes(Model model) {
        model.addAttribute(
                "tiposDocumento",
                opciones(entry("DNI", "DNI"), entry("CUIL", "CUIL"), entry("CUIT", "CUIT")));
        model.addAttribute(
                "generos",
                opciones(
                        entry("FEMININO", "Femenino"),
                        entry("MASCULINO", "Masculino"),
                        entry("OTRO", "Otro")));
    }

    private void cargarOpcionesJuridico(Model model) {
        model.addAttribute(
                "tiposJuridico",
                opciones(
                        entry("GUBERNAMENTAL", "Organismo gubernamental"),
                        entry("ONG", "ONG"),
                        entry("EMPRESA", "Empresa"),
                        entry("INSTITUCION", "Institución")));
        model.addAttribute(
                "rubros",
                opciones(
                        "Alimentos",
                        "Indumentaria",
                        "Tecnología",
                        "Salud",
                        "Educación",
                        "Logística",
                        "Construcción",
                        "Servicios financieros",
                        "Otro"));
    }

    private void cargarOpcionesEntidad(Model model) {
        model.addAttribute(
                "tiposEntidadBeneficiaria",
                opciones(
                        entry("ESCUELA", "Escuela"),
                        entry("COMEDOR", "Comedor"),
                        entry("ESPACIO_TUTORIAS", "Espacio de tutorías"),
                        entry("HOGAR_CHICOS", "Hogar de chicos"),
                        entry("HOSPITAL", "Hospital"),
                        entry("ESCUELA_RURAL", "Escuela rural"),
                        entry("CLUB_SOCIAL", "Club social")));
    }

    private Map<String, String> opciones(String... valores) {
        Map<String, String> map = new LinkedHashMap<>();
        for (String valor : valores) {
            map.put(valor, valor);
        }
        return map;
    }

    @SafeVarargs
    private Map<String, String> opciones(Map.Entry<String, String>... entradas) {
        Map<String, String> map = new LinkedHashMap<>();
        for (Map.Entry<String, String> entrada : entradas) {
            map.put(entrada.getKey(), entrada.getValue());
        }
        return map;
    }

    private Map.Entry<String, String> entry(String clave, String valor) {
        return Map.entry(clave, valor);
    }

    private void registrarFalloAutenticacion(AuthIntegrationException error) {
        Throwable causa = error.getCause();
        if (causa instanceof org.springframework.web.client.HttpClientErrorException rechazo
                && rechazo.getStatusCode().value() != 408
                && rechazo.getStatusCode().value() != 429) return;
        log.warn(
                "Operación de autenticación sin completar: errorTipo={}",
                causa == null
                        ? error.getClass().getSimpleName()
                        : causa.getClass().getSimpleName());
    }
}
