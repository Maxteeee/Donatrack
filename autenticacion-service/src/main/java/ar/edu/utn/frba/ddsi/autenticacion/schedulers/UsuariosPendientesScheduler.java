package ar.edu.utn.frba.ddsi.autenticacion.schedulers;

import ar.edu.utn.frba.ddsi.autenticacion.config.LimpiezaProperties;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Da de baja los usuarios que quedaron PENDIENTE y que el Servicio de Donaciones nunca confirmo. El
 * corte temporal se calcula aca y se le pasa al service, que no depende del reloj.
 */
@Slf4j
@Component
public class UsuariosPendientesScheduler {

    private static final long CORRIMIENTO_INICIAL_MS = 60_000;
    private static final long INTERVALO_MS = 3_600_000;

    private final UsuarioService usuarioService;
    private final LimpiezaProperties properties;

    public UsuariosPendientesScheduler(
            UsuarioService usuarioService, LimpiezaProperties properties) {
        this.usuarioService = usuarioService;
        this.properties = properties;
    }

    @Scheduled(initialDelay = CORRIMIENTO_INICIAL_MS, fixedRate = INTERVALO_MS)
    public void limpiarUsuariosPendientes() {
        Instant limite = Instant.now().minus(properties.pendientesHoras(), ChronoUnit.HOURS);

        int eliminados = usuarioService.eliminarPendientesVencidos(limite);

        if (eliminados > 0) {
            log.info(
                    "Limpieza de usuarios pendientes: {} eliminados con antiguedad mayor a {}h",
                    eliminados,
                    properties.pendientesHoras());
        }
    }
}
