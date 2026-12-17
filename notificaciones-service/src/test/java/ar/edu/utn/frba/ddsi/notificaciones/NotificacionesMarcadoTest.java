package ar.edu.utn.frba.ddsi.notificaciones;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.notificaciones.controllers.NotificacionesLecturaController;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesLecturaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificacionesMarcadoTest {
    private NotificacionRepository repository;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        repository = mock(NotificacionRepository.class);
        mvc =
                MockMvcBuilders.standaloneSetup(
                                new NotificacionesLecturaController(
                                        new NotificacionesLecturaService(repository)))
                        .build();
    }

    @ParameterizedTest
    @EnumSource(TipoDestinatario.class)
    void marcadoUsaLaParejaExternaYRespondeSinContenido(TipoDestinatario tipo) throws Exception {
        when(repository.marcarTodasComoLeidas(tipo, 501L)).thenReturn(3);

        mvc.perform(
                        patch("/notificaciones/leidas")
                                .param("destinatarioTipo", tipo.name())
                                .param("destinatarioId", "501"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(repository).marcarTodasComoLeidas(tipo, 501L);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void sinPendientesOAlRepetirElMarcadoRespondeSinContenido() throws Exception {
        when(repository.marcarTodasComoLeidas(TipoDestinatario.DONANTE, 501L)).thenReturn(0);

        for (int intento = 0; intento < 2; intento++) {
            mvc.perform(
                            patch("/notificaciones/leidas")
                                    .param("destinatarioTipo", "DONANTE")
                                    .param("destinatarioId", "501"))
                    .andExpect(status().isNoContent());
        }

        verify(repository, times(2)).marcarTodasComoLeidas(TipoDestinatario.DONANTE, 501L);
        verifyNoMoreInteractions(repository);
    }
}
