package ar.edu.utn.frba.ddsi.notificaciones;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// Hice este exclude porque no me corria la app por un tema de conflictos con la BD que no esta
// configurada
// A futuro se tendria que sacar
// TODO
@SpringBootApplication
@ConfigurationPropertiesScan
public class NotificacionesServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(NotificacionesServiceApplication.class, args);
    }
}
