package ar.edu.utn.frba.ddsi.donaciones.schedulers;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.RecordatorioInactividadService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.concurrent.ThreadLocalRandom;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class InactividadDonantesScheduler {
    private final DonanteRepository repo;
    private final RecordatorioInactividadService notificaciones;

    public InactividadDonantesScheduler(
            DonanteRepository repo, RecordatorioInactividadService notificaciones) {
        this.repo = repo;
        this.notificaciones = notificaciones;
    }

    @Scheduled(cron = "0 0 8 * * *") // todos los días a las 8am
    public void notificarInactivos() {
        log.debug("Inicio de búsqueda de donantes inactivos");

        var inactivos = repo.buscarDonantesInactivosDesde(LocalDate.now().minusDays(20));
        inactivos.forEach(
                i ->
                        notificaciones.solicitar(
                                i,
                                new ContenidoNotificacionDTO(
                                        TipoNotificacion.INACTIVIDAD,
                                        "Te extrañamos",
                                        mensaje(),
                                        Instant.now())));
        if (!inactivos.isEmpty())
            log.info("Recordatorios de inactividad solicitados: donantes={}", inactivos.size());
    }

    private String mensaje() {
        String[] frases = {
            "¡Te extrañamos! Acordate de que sos parte de la ingenería mas linda: construir puentes directos al corazón.",
            "¡Volvé pronto! Te necesitamos mas que nunca.",
            "Tu ayuda hace falta. Hace más de 20 días que no sabemos de vos.",
            "La UTN te necesita. ¡Hace más de 20 días que no sabemos nada de vos!",
            "¡Te echamos de menos! Hace más de 20 días que no sumás tu granito de arena."
        };

        int indiceRandom = ThreadLocalRandom.current().nextInt(frases.length);

        return frases[indiceRandom];
    }
}
