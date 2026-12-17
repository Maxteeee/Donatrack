package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.HitoAlcanzado;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.repositories.HitoAlcanzadoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.task.TaskExecutor;

@ExtendWith(MockitoExtension.class)
class DifusorDeHitosServiceTest {

    @Mock private HitoAlcanzadoRepository hitoAlcanzadoRepository;
    @Mock private DifusorDeHitosWorker difusorDeHitosWorker;
    @Mock private TaskExecutor difusionExecutor;

    private DifusorDeHitosService difusorDeHitosService;

    @BeforeEach
    void preparar() {
        difusorDeHitosService =
                new DifusorDeHitosService(
                        hitoAlcanzadoRepository, difusorDeHitosWorker, difusionExecutor);
        doAnswer(
                        invocacion -> {
                            invocacion.<Runnable>getArgument(0).run();
                            return null;
                        })
                .when(difusionExecutor)
                .execute(any(Runnable.class));
    }

    @Test
    void notificarHitoAlcanzado_cuandoSeRecibeHito_entoncesGuardaYEncolaDifusion() {
        // Arrange
        Perfil perfil = mock(Perfil.class);
        HitoAlcanzado hito =
                new HitoAlcanzado(perfil, "Juan Perez", "Hito 1", "Descripción del hito 1");

        // Act
        difusorDeHitosService.notificarHitoAlcanzado(hito);

        // Assert
        verify(hitoAlcanzadoRepository).save(hito);
        verify(difusionExecutor).execute(any(Runnable.class));
        verify(difusorDeHitosWorker).difundirPendientes();
    }
}
