package ar.edu.utn.frba.ddsi.logisticaservice.simulator;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class CamionSimuladorTest {
    @Test
    void detenerCancelaLaTareaAnteriorAntesDeReiniciar() {
        ScheduledExecutorService scheduler = mock(ScheduledExecutorService.class);
        ScheduledFuture<?> primera = mock(ScheduledFuture.class);
        ScheduledFuture<?> segunda = mock(ScheduledFuture.class);
        doReturn(primera, segunda)
                .when(scheduler)
                .scheduleAtFixedRate(any(Runnable.class), eq(0L), eq(5L), eq(TimeUnit.SECONDS));
        CamionSimulador simulador =
                new CamionSimulador(new ObjectMapper(), "tcp://localhost:1883", scheduler);
        simulador.iniciar("truck-a");
        simulador.iniciar("truck-a");
        verify(scheduler)
                .scheduleAtFixedRate(any(Runnable.class), eq(0L), eq(5L), eq(TimeUnit.SECONDS));
        simulador.detener("truck-a");
        verify(primera).cancel(false);
        simulador.iniciar("truck-a");
        verify(scheduler, times(2))
                .scheduleAtFixedRate(any(Runnable.class), eq(0L), eq(5L), eq(TimeUnit.SECONDS));
        simulador.detenerTodas();
        verify(segunda).cancel(false);
        verify(scheduler).shutdown();
    }
}
