package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Coordina el alta de un perfil que viene acompañada de cuentas de autenticación (registro público
 * desde el frontend). Persiste primero el perfil en donaciones y recién después activa las cuentas
 * en autenticación; ante cualquier fallo revierte el alta completa: da de baja todas las cuentas en
 * autenticación y ejecuta la compensación local que le pase el llamador, de modo que un 5xx nunca
 * deje perfiles persistidos apuntando a cuentas inexistentes ni cuentas activas sin perfil.
 */
@Slf4j
@Component
public class ActivadorUsuarios {

    private final AutenticacionPort autenticacionPort;

    public ActivadorUsuarios(AutenticacionPort autenticacionPort) {
        this.autenticacionPort = autenticacionPort;
    }

    /**
     * Da de alta un perfil junto con las cuentas de autenticación que lo acompañan (una o más,
     * según el tipo de alta). Si falla la persistencia o la activación, revierte todo lo hecho:
     * baja best-effort de cada cuenta en autenticación, compensación local best-effort y
     * repropagación del error original.
     */
    public <T> T alta(List<Long> usuarioAuthIds, Supplier<T> persistencia, Runnable compensacion) {
        List<Long> cuentas = cuentasValidas(usuarioAuthIds);

        T perfil;
        try {
            perfil = persistencia.get();
        } catch (RuntimeException e) {
            revertirAlta(cuentas, compensacion);
            throw e;
        }

        activar(cuentas, compensacion);

        return perfil;
    }

    /**
     * Activa en autenticación cada usuarioAuthId. Si alguna activación falla, da de baja todas las
     * cuentas del alta (las ya activadas y las que quedaron pendientes) y ejecuta la compensación
     * local antes de repropagar el error.
     */
    public void activar(List<Long> usuarioAuthIds, Runnable compensacion) {
        List<Long> cuentas = cuentasValidas(usuarioAuthIds);

        try {
            for (Long usuarioAuthId : cuentas) {
                autenticacionPort.activarUsuario(usuarioAuthId);
            }
        } catch (RuntimeException e) {
            revertirAlta(cuentas, compensacion);
            throw e;
        }
    }

    private List<Long> cuentasValidas(List<Long> usuarioAuthIds) {
        if (usuarioAuthIds == null) {
            return List.of();
        }

        return usuarioAuthIds.stream().filter(Objects::nonNull).distinct().toList();
    }

    private void revertirAlta(List<Long> cuentas, Runnable compensacion) {
        for (Long usuarioAuthId : cuentas) {
            try {
                ObservabilidadAlta.actual()
                        .ejecutar(
                                "compensar_cuenta",
                                "cuenta",
                                () -> autenticacionPort.eliminarUsuario(usuarioAuthId));
            } catch (RuntimeException e) {
                log.error(
                        "No se pudo dar de baja el usuario de autenticación {} al revertir un alta fallida",
                        usuarioAuthId,
                        e);
            }
        }

        try {
            ObservabilidadAlta.actual().ejecutar("compensar_perfil", "perfil", compensacion);
        } catch (RuntimeException e) {
            log.error("No se pudo compensar el perfil al revertir un alta fallida", e);
        }
    }
}
