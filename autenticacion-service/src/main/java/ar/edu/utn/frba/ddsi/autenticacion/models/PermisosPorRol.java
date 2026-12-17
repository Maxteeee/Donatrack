package ar.edu.utn.frba.ddsi.autenticacion.models;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import java.util.List;
import java.util.Map;

public final class PermisosPorRol {

    private static final Map<RolUsuario, List<Permiso>> BASE =
            Map.of(
                    RolUsuario.DONANTE_HUMANO, List.of(Permiso.GESTIONAR_DONACIONES),
                    RolUsuario.REPRESENTANTE_DONANTE_JURIDICO,
                            List.of(Permiso.GESTIONAR_DONANTES, Permiso.GESTIONAR_DONACIONES),
                    RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA,
                            List.of(Permiso.GESTIONAR_NECESIDADES),
                    RolUsuario.CHOFER, List.of(),
                    RolUsuario.ADMINISTRADOR,
                            List.of(
                                    Permiso.GESTIONAR_DONANTES,
                                    Permiso.GESTIONAR_ENTIDADES_BENEFICIARIAS,
                                    Permiso.GESTIONAR_DONACIONES,
                                    Permiso.GESTIONAR_NECESIDADES,
                                    Permiso.GESTIONAR_ASIGNACIONES,
                                    Permiso.GESTIONAR_INCENTIVOS,
                                    Permiso.GESTIONAR_USUARIOS,
                                    Permiso.VER_ESTADISTICAS));

    private PermisosPorRol() {}

    public static List<Permiso> baseDe(RolUsuario rol) {
        return BASE.getOrDefault(rol, List.of());
    }
}
