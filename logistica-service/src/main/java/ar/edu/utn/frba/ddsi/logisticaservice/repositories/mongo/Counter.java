package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity("counters")
public class Counter { // para ids secuenciales
    @Id private String id;
    private Long seq;
}
