package ar.edu.utn.frba.ddsi.logisticaservice.repositories.mongo;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import dev.morphia.annotations.IndexOptions;
import dev.morphia.annotations.Indexed;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity("callback_events")
public class CallbackEvent {

    @Id private String id;

    @Indexed(options = @IndexOptions(expireAfterSeconds = 86400)) // 24 horas
    private Instant recibidoEn;

    public CallbackEvent(String id) {
        this.id = id;
        this.recibidoEn = Instant.now();
    }
}
