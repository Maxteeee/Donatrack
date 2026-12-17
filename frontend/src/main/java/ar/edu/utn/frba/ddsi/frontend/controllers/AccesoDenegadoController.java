package ar.edu.utn.frba.ddsi.frontend.controllers;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.menu.SidebarMenuProvider;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Página de acceso denegado: se muestra cuando el usuario está autenticado pero su rol no le da
 * acceso a la sección que intentó abrir.
 *
 * <p>No expone el rol real ni la ruta pedida, sólo un código de referencia para soporte.
 */
@Controller
public class AccesoDenegadoController {

    private static final String FORMATO_REFERENCIA = "ACC-[0-9A-F]{6}";

    private final AuthRestClient authRestClient;
    private final SidebarMenuProvider sidebarMenuProvider;

    public AccesoDenegadoController(
            AuthRestClient authRestClient, SidebarMenuProvider sidebarMenuProvider) {
        this.authRestClient = authRestClient;
        this.sidebarMenuProvider = sidebarMenuProvider;
    }

    @GetMapping("/acceso-denegado")
    public String mostrarAccesoDenegado(Model model, @RequestParam(required = false) String ref) {
        UsuarioDTO usuario = authRestClient.obtenerUsuarioActual();
        model.addAttribute(
                "homePath", sidebarMenuProvider.homePorRol(usuario == null ? null : usuario.rol()));
        model.addAttribute("referencia", referenciaValida(ref));
        model.addAttribute("cssAdicional", "acceso-denegado.css");
        return "acceso-denegado/acceso-denegado";
    }

    /**
     * El código de referencia viene por query string, así que sólo se muestra si tiene el formato
     * que genera el handler: cualquier otra cosa se ignora.
     */
    private String referenciaValida(String ref) {
        return ref != null && ref.matches(FORMATO_REFERENCIA) ? ref : null;
    }
}
