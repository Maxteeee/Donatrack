package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.services.PropuestasService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class AlgoritmosScheduler {
    private final PropuestasService propuestasService;

    public AlgoritmosScheduler(PropuestasService propuestasService) {
        this.propuestasService = propuestasService;
    }

    @Scheduled(cron = "0 0 3 * * *") // todos los días a las 3am (horario de baja carga)
    public void ejecutarAlgoritmosDeAsignacion() {
        log.debug("Inicio de algoritmos de asignación");
        propuestasService.ejecutarAlgoritmos();
    }
}
