package ar.edu.utn.frba.ddsi.logisticaservice.utils.mapper;

import ar.edu.utn.frba.ddsi.logisticaservice.dto.planificador.response.StopDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.models.entities.Parada;
import java.time.OffsetDateTime;

public final class ParadaMapper {
    private ParadaMapper() {}

    public static Parada construirParadaSinEntrega(StopDTO stop) {
        Parada parada = new Parada();
        parada.setNumeroParada(stop.stopNumber());
        parada.setHoraArribo(OffsetDateTime.parse(stop.estimatedArrivalTime()).toLocalDateTime());
        return parada;
    }
}
