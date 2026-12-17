package ar.edu.utn.frba.ddsi.frontend.web;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.menu.MenuItem;
import ar.edu.utn.frba.ddsi.frontend.menu.SidebarMenuProvider;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

// Inyecta automaticamente menuItems y usuarioActual dejando los controllers mas limpios
@ControllerAdvice
public class GlobalModelAttributes {

    private final AuthRestClient authRestClient;
    private final SidebarMenuProvider sidebarMenuProvider;

    public GlobalModelAttributes(
            AuthRestClient authRestClient, SidebarMenuProvider sidebarMenuProvider) {
        this.authRestClient = authRestClient;
        this.sidebarMenuProvider = sidebarMenuProvider;
    }

    @ModelAttribute("usuarioActual")
    public UsuarioDTO usuarioActual() {
        return authRestClient.obtenerUsuarioActual();
    }

    // para resaltar la opcion de la sidebar en la q se esta
    @ModelAttribute("rutaActual")
    public String rutaActual(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("menuItems")
    public List<MenuItem> menuItems() {
        UsuarioDTO usuario = authRestClient.obtenerUsuarioActual();
        return usuario == null ? List.of() : sidebarMenuProvider.obtenerMenuPorRol(usuario.rol());
    }
}
