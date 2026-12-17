package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadesService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class EtapasNecesidadScheduler {

    private final NecesidadesService necesidadesService;

    public EtapasNecesidadScheduler(NecesidadesService necesidadesService) {
        this.necesidadesService = necesidadesService;
    }

    @Scheduled(cron = "0 5 0 * * *") // todos los días a las 00:05
    public void ejecutarCreacionDeEtapas() {
        log.debug("Inicio de creación de etapas de necesidad");
        necesidadesService.crearEtapas();
    }
}
