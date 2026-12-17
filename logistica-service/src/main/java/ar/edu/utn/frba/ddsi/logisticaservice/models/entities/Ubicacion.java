package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Id;
import dev.morphia.annotations.Property;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Entity("ubicaciones")
public class Ubicacion {

    @Id private String camionId; // Se mantiene String por acoplamiento con Camion.id (externo)

    private double latitud;
    private double longitud;

    @Property("timestamp")
    private Instant timestamp;

    public Ubicacion(String camionId, double latitud, double longitud, Instant timestamp) {
        this.camionId = camionId;
        this.latitud = latitud;
        this.longitud = longitud;
        this.timestamp = timestamp;
    }
}
