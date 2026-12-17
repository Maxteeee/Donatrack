package ar.edu.utn.frba.ddsi.frontend.menu;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Única fuente de verdad sobre qué opciones de menú ve cada rol en la sidebar. Ningún fragment de
 * Thymeleaf decide "si el rol es X mostrar Y": el HTML solo itera la lista que este componente
 * entrega. Agregar, quitar o reordenar una opción de menú para un rol se hace acá, en un único
 * lugar, y se refleja en toda la app automáticamente.
 *
 * <p>Los dos roles de donante comparten el mismo menú: un representante de donante jurídico opera
 * sobre el mismo circuito de donaciones que un donante humano.
 */
@Component
public class SidebarMenuProvider {

    /** Todas las cuentas que crea el sistema arrancan con una contraseña temporal. */
    private static final MenuItem CAMBIAR_CONTRASENIA =
            new MenuItem("Cambiar contraseña", CuentaRutas.CAMBIAR_CONTRASENIA, "bi-key");

    private static final List<MenuItem> MENU_DONANTE =
            List.of(
                    new MenuItem("Mis donaciones", "/donante/mis-donaciones", "bi-box-seam"),
                    new MenuItem(
                            "Entidades beneficiarias",
                            "/donante/entidades-beneficiarias",
                            "bi-building"),
                    new MenuItem("Incentivos", "/donante/incentivos", "bi-gift"),
                    new MenuItem("Mapa de seguimiento", "/donante/mapa-seguimiento", "bi-geo-alt"),
                    new MenuItem("Notificaciones", "/donante/notificaciones", "bi-bell"),
                    CAMBIAR_CONTRASENIA);

    private static final List<MenuItem> MENU_ENTIDAD =
            List.of(
                    new MenuItem(
                            "Necesidades",
                            "/entidad-beneficiaria/necesidades",
                            "bi-clipboard-check"),
                    new MenuItem(
                            "Donaciones asignadas",
                            "/entidad-beneficiaria/donaciones-asignadas",
                            "bi-box-seam"),
                    new MenuItem(
                            "Mapa de seguimiento",
                            "/entidad-beneficiaria/mapa-seguimiento",
                            "bi-geo-alt"),
                    new MenuItem(
                            "Notificaciones", "/entidad-beneficiaria/notificaciones", "bi-bell"),
                    CAMBIAR_CONTRASENIA);

    private static final List<MenuItem> MENU_ADMIN =
            List.of(
                    new MenuItem("Ingresos", "/admin/ingresos", "bi-graph-up"),
                    new MenuItem("Categorías", "/admin/categorias", "bi-tags"),
                    new MenuItem("Gestión de depósito", "/admin/deposito", "bi-house-gear"),
                    new MenuItem("Logística", "/admin/logistica", "bi-truck"),
                    new MenuItem("Ranking", "/admin/ranking", "bi-trophy"),
                    CAMBIAR_CONTRASENIA);

    private static final List<MenuItem> MENU_CHOFER =
            List.of(new MenuItem("Mi recorrido", "/chofer", "bi-truck"), CAMBIAR_CONTRASENIA);

    private static final Map<RolUsuario, List<MenuItem>> MENU_POR_ROL =
            Map.of(
                    RolUsuario.DONANTE_HUMANO,
                    MENU_DONANTE,
                    RolUsuario.REPRESENTANTE_DONANTE_JURIDICO,
                    MENU_DONANTE,
                    RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA,
                    MENU_ENTIDAD,
                    RolUsuario.ADMINISTRADOR,
                    MENU_ADMIN,
                    RolUsuario.CHOFER,
                    MENU_CHOFER);

    public List<MenuItem> obtenerMenuPorRol(RolUsuario rol) {
        return MENU_POR_ROL.getOrDefault(rol, List.of());
    }

    /**
     * Primera opción del menú del rol: es la pantalla de inicio de su portal. Si el rol no tiene
     * menú, se cae en la landing, que es pública.
     */
    public String homePorRol(RolUsuario rol) {
        List<MenuItem> menu = obtenerMenuPorRol(rol);
        return menu.isEmpty() ? "/" : menu.get(0).url();
    }
}
