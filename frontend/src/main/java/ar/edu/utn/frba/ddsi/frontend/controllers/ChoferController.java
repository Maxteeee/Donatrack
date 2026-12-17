package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ChoferController {

    private final AuthRestClient authRestClient;
    private final LogisticaRestClient logisticaRestClient;

    public ChoferController(
            AuthRestClient authRestClient, LogisticaRestClient logisticaRestClient) {
        this.authRestClient = authRestClient;
        this.logisticaRestClient = logisticaRestClient;
    }

    @GetMapping("/chofer")
    public String panel(Model model) {
        UsuarioDTO usuario = authRestClient.obtenerUsuarioActual();
        CamionDTO camion = logisticaRestClient.obtenerCamionDeChofer(usuario.id());
        model.addAttribute("usuario", usuario);
        model.addAttribute("camion", camion);
        return "chofer/panel";
    }

    @PostMapping("/chofer/iniciar-ruta")
    public String iniciarRuta(RedirectAttributes attributes) {
        UsuarioDTO usuario = authRestClient.obtenerUsuarioActual();
        logisticaRestClient.iniciarRutaDeChofer(usuario.id());
        attributes.addFlashAttribute("mensaje", "Recorrido iniciado correctamente.");
        return "redirect:/chofer";
    }
}
