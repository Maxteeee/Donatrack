package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.menu.CuentaRutas;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CambiarContraseniaFormDTO;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Cambio de la contraseña propia, para cualquier rol con sesión iniciada. */
@Controller
public class CuentaController {
    private static final String VISTA = "cuenta/cambiar-contrasena";
    private static final String FORM = "form";
    // Reusa los estilos de formulario que ya usan las pantallas del administrador.
    private static final String CSS_FORMULARIOS = "admin.css";

    private final AuthRestClient authRestClient;

    public CuentaController(AuthRestClient authRestClient) {
        this.authRestClient = authRestClient;
    }

    @GetMapping(CuentaRutas.CAMBIAR_CONTRASENIA)
    public String mostrar(Model model) {
        model.addAttribute(FORM, new CambiarContraseniaFormDTO());
        model.addAttribute("cssAdicional", CSS_FORMULARIOS);
        return VISTA;
    }

    @PostMapping(CuentaRutas.CAMBIAR_CONTRASENIA)
    public String cambiar(
            @Valid @ModelAttribute(FORM) CambiarContraseniaFormDTO form,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes) {
        model.addAttribute("cssAdicional", CSS_FORMULARIOS);
        if (!result.hasFieldErrors("nueva")
                && !result.hasFieldErrors("confirmacion")
                && !form.getNueva().equals(form.getConfirmacion())) {
            result.rejectValue(
                    "confirmacion", "ContraseniasDistintas", "Las contraseñas no coinciden");
        }
        if (result.hasErrors()) return VISTA;
        try {
            authRestClient.cambiarContrasenia(form.getActual(), form.getNueva());
        } catch (AuthIntegrationException e) {
            result.reject("cambioFallido", e.getMessage());
            return VISTA;
        }
        redirectAttributes.addFlashAttribute("mensajeExito", "Listo, tu contraseña se actualizó.");
        return "redirect:" + CuentaRutas.CAMBIAR_CONTRASENIA;
    }
}
