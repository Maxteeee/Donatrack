package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.clients.N8nWebhookClient;
import ar.edu.utn.frba.ddsi.incentivos.dto.HitoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.HitoAlcanzado;
import ar.edu.utn.frba.ddsi.incentivos.repositories.HitoAlcanzadoRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DifusorDeHitosWorker {

    private final N8nWebhookClient n8nClient;
    private final HitoAlcanzadoRepository hitoAlcanzadoRepository;

    public void difundirPendientes() {
        List<HitoAlcanzado> pendientes = hitoAlcanzadoRepository.findByFueDifundidoFalse();
        for (HitoAlcanzado hito : pendientes) {
            HitoNotificacionDTO payload =
                    new HitoNotificacionDTO(
                            hito.getDonanteNombre(), hito.getNombreHito(), hito.getDescripcion());
            if (n8nClient.enviarNotificacionYObtenerResultado(payload)) {
                hito.marcarComoDifundido();
                hitoAlcanzadoRepository.save(hito);
            } else {
                log.warn(
                        "El hito queda pendiente para reintento: hitoId={}, nombre={}",
                        hito.getId(),
                        hito.getNombreHito());
            }
        }
    }
}
