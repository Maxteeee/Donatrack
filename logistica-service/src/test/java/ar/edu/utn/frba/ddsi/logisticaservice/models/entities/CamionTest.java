package ar.edu.utn.frba.ddsi.logisticaservice.models.entities;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class CamionTest {

    @Test
    void asignarRutaNoLaMarcaComoIniciadaYFinalizarLaLimpia() {
        Camion camion = new Camion("AA123BB", 10.0, 2.0, 500.0);
        Ruta ruta =
                new Ruta("ruta-1", LocalDateTime.now(), LocalDateTime.now().plusHours(2), 10.0, 60);

        camion.asignarRuta(ruta);

        assertFalse(camion.isRutaIniciada());

        camion.iniciarRutaActual();
        assertTrue(camion.isRutaIniciada());

        camion.finalizarRutaActual();
        assertFalse(camion.isRutaIniciada());
    }
}
