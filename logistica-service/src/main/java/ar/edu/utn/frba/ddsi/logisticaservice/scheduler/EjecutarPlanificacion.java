package ar.edu.utn.frba.ddsi.logisticaservice.scheduler;

import ar.edu.utn.frba.ddsi.logisticaservice.services.RutaService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EjecutarPlanificacion {

    private final RutaService rutaService;

    // 24 horas asi no jode por ahora
    @Scheduled(fixedRate = 86_400_000)
    public void ejecutarPlanificacion() {
        rutaService.planificarRutasDelDiaSiguiente();
    }
}
