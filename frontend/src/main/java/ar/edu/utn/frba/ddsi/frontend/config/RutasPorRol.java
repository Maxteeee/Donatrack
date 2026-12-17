package ar.edu.utn.frba.ddsi.frontend.config;

import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.util.List;
import java.util.Map;

/**
 * Única fuente de verdad sobre qué rutas puede visitar cada rol.
 *
 * <p>Spring Security arma sus matchers con estos prefijos y el login los usa para decidir si puede
 * devolver al usuario a la página que pidió antes de redirigirlo.
 */
public final class RutasPorRol {

    public static final String ADMIN = "/admin";
    public static final String DONANTE = "/donante";
    public static final String ENTIDAD = "/entidad-beneficiaria";
    public static final String CHOFER = "/chofer";

    private static final Map<RolUsuario, List<String>> PREFIJOS_POR_ROL =
            Map.of(
                    RolUsuario.ADMINISTRADOR, List.of(ADMIN),
                    RolUsuario.DONANTE_HUMANO, List.of(DONANTE),
                    RolUsuario.REPRESENTANTE_DONANTE_JURIDICO, List.of(DONANTE),
                    RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA, List.of(ENTIDAD),
                    RolUsuario.CHOFER, List.of(CHOFER));

    private RutasPorRol() {}

    /**
     * Indica si el rol puede visitar la ruta. Sólo cuenta como permitido lo que cae dentro de su
     * namespace: "/admin" y "/administracion" no son lo mismo.
     */
    public static boolean permitido(RolUsuario rol, String ruta) {
        if (rol == null || ruta == null) {
            return false;
        }
        return PREFIJOS_POR_ROL.getOrDefault(rol, List.of()).stream()
                .anyMatch(prefijo -> ruta.equals(prefijo) || ruta.startsWith(prefijo + "/"));
    }
}
