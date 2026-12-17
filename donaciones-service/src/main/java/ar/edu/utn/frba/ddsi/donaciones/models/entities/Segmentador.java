package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class Segmentador {

    public List<DonacionSegmentada> segmentar(Donante donante, DonacionCargada donacionCargada) {

        if (donacionCargada == null) {
            throw new IllegalArgumentException("La donación no puede ser nula");
        }

        List<DonacionSegmentada> segmentadas =
                donacionCargada.getBienes().stream()
                        .collect(Collectors.groupingBy(this::claveDeSegmentacion))
                        .entrySet()
                        .stream()
                        .map(
                                entry ->
                                        new DonacionSegmentada(
                                                entry.getKey().subCategoria(),
                                                entry.getValue(),
                                                donacionCargada,
                                                donante))
                        .toList();

        donacionCargada.agregarDonacionesSegmentadas(segmentadas);

        return segmentadas;
    }

    /* Dos bienes con la misma (subCategoria, fechaVencimiento, usado) van a la misma DonacionSegmentada.
      Si cualquiera difiere, se separan.
    */
    private SegmentacionKey claveDeSegmentacion(Bien bien) {
        return new SegmentacionKey(
                bien.getSubCategoria(),
                bien.getFechaVencimiento(), // null si no es perecedero → agrupa junto
                bien.getUsado() // null si el estado no aplica → agrupa junto
                );
    }
}
