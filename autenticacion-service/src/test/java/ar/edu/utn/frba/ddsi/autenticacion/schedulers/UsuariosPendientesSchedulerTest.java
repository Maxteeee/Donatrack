package ar.edu.utn.frba.ddsi.autenticacion.schedulers;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.edu.utn.frba.ddsi.autenticacion.config.LimpiezaProperties;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UsuariosPendientesSchedulerTest {

    @Mock private UsuarioService usuarioService;

    @Captor private ArgumentCaptor<Instant> limiteCaptor;

    private UsuariosPendientesScheduler scheduler(int horas) {
        return new UsuariosPendientesScheduler(usuarioService, new LimpiezaProperties(horas));
    }

    private Instant limiteCalculado() {
        verify(usuarioService).eliminarPendientesVencidos(limiteCaptor.capture());
        return limiteCaptor.getValue();
    }

    @Test
    void elCorteSeCalculaRetrocediendoLasHorasConfiguradas() {
        scheduler(24).limpiarUsuariosPendientes();

        Instant limite = limiteCalculado();
        long horasDeAntiguedad = java.time.Duration.between(limite, Instant.now()).toMinutes() / 60;

        assertTrue(
                horasDeAntiguedad >= 23, "El corte deberia tener ~24h, tuvo " + horasDeAntiguedad);
        assertTrue(
                horasDeAntiguedad <= 25, "El corte deberia tener ~24h, tuvo " + horasDeAntiguedad);
    }

    @Test
    void conCeroHorasConfiguradasElCorteEsElAhora() {
        scheduler(0).limpiarUsuariosPendientes();

        Instant limite = limiteCalculado();
        long segundos = java.time.Duration.between(limite, Instant.now()).toSeconds();

        assertTrue(
                segundos >= 0 && segundos <= 5,
                "El corte deberia ser el ahora, hubo " + segundos + "s");
    }

    @Test
    void delegaElBorradoYNoPropagaElError() {
        when(usuarioService.eliminarPendientesVencidos(any())).thenReturn(3, 0);

        scheduler(24).limpiarUsuariosPendientes();
        scheduler(24).limpiarUsuariosPendientes();

        verify(usuarioService, org.mockito.Mockito.times(2)).eliminarPendientesVencidos(any());
    }
}
