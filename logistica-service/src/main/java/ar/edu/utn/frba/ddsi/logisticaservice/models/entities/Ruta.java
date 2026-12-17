package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import ar.edu.utn.frba.ddsi.logisticaservice.exceptions.domain.BusinessRuleException;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity("rutas")
public class Ruta {

    @Id private String id; // ID externo del proveedor de routing, se mantiene String
    private String camionId;
    private LocalDateTime inicio;
    private LocalDateTime fin;
    private Double distanciaKms;
    private Integer distanciaMins;
    private List<Parada> paradas;

    public Ruta(
            String id,
            LocalDateTime inicio,
            LocalDateTime fin,
            Double distanciaKms,
            Integer distanciaMins) {
        if (id == null) {
            throw new BusinessRuleException("El ID es obligatorio");
        }
        if (inicio == null || fin == null) {
            throw new BusinessRuleException("Las fechas de inicio y fin son obligatorias");
        }
        if (fin.isBefore(inicio)) {
            throw new BusinessRuleException(
                    "La fecha de fin no puede ser anterior a la fecha de inicio");
        }

        this.id = id;
        this.inicio = inicio;
        this.fin = fin;
        this.distanciaKms = distanciaKms;
        this.distanciaMins = distanciaMins;
        this.paradas = new ArrayList<>();
    }

    public void agregarParada(Parada parada) {
        if (parada == null) {
            throw new BusinessRuleException("La parada no puede ser nula");
        }
        if (parada.getHoraArribo().isBefore(this.inicio)
                || parada.getHoraArribo().isAfter(this.fin)) {
            throw new BusinessRuleException(
                    "La hora de arribo de la parada debe estar dentro del horario de la ruta");
        }

        boolean ordenOcupado =
                this.paradas.stream()
                        .anyMatch(p -> p.getNumeroParada().equals(parada.getNumeroParada()));

        if (ordenOcupado) {
            throw new BusinessRuleException(
                    "Ya existe una parada con el número de orden " + parada.getNumeroParada());
        }

        this.paradas.add(parada);
    }
}
