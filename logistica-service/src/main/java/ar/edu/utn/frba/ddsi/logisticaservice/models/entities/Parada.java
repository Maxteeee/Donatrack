package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import dev.morphia.annotations.Embedded;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Embedded
public class Parada {
    private Integer numeroParada;
    private Long entregaId;
    private LocalDateTime horaArribo;
}
