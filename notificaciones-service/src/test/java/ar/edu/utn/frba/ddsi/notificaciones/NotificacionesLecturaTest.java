package ar.edu.utn.frba.ddsi.notificaciones;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.notificaciones.controllers.NotificacionesConsultaController;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoDestinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.TipoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.repositories.notificacion.NotificacionRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesConsultaService;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class NotificacionesLecturaTest {
    private NotificacionRepository repository;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        repository = mock(NotificacionRepository.class);
        var consultas = new NotificacionesConsultaService(repository);
        mvc =
                MockMvcBuilders.standaloneSetup(new NotificacionesConsultaController(consultas))
                        .build();
    }

    @ParameterizedTest
    @EnumSource(TipoDestinatario.class)
    void consultaPorIdentidadExternaYDevuelveSoloDatosDeLaBandeja(TipoDestinatario tipo)
            throws Exception {
        var reciente = aviso(20L, false, "2026-10-10T01:30:00Z");
        var anterior = aviso(19L, true, "2026-10-09T01:30:00Z");
        when(repository.findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
                        tipo, 501L))
                .thenReturn(List.of(reciente, anterior));

        mvc.perform(
                        get("/notificaciones")
                                .param("destinatarioTipo", tipo.name())
                                .param("destinatarioId", "501"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .json(
                                        """
                        [{"id":20,"tipo":"EN_CAMINO","titulo":"Donación en camino","mensaje":"Aviso real",
                          "fechaEmision":"2026-10-10T01:30:00Z","leida":false},
                         {"id":19,"tipo":"EN_CAMINO","titulo":"Donación en camino","mensaje":"Aviso real",
                          "fechaEmision":"2026-10-09T01:30:00Z","leida":true}]
                        """,
                                        org.springframework.test.json.JsonCompareMode.STRICT))
                .andExpect(jsonPath("$[0].contacto").doesNotExist())
                .andExpect(jsonPath("$[0].medio").doesNotExist());

        verify(repository)
                .findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(tipo, 501L);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void sinNotificacionesDevuelveListaVaciaSinRegistrarContactos() throws Exception {
        when(repository.findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
                        TipoDestinatario.DONANTE, 501L))
                .thenReturn(List.of());
        mvc.perform(
                        get("/notificaciones")
                                .param("destinatarioTipo", "DONANTE")
                                .param("destinatarioId", "501"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        verify(repository)
                .findByDestinatarioTipoAndDestinatarioIdOrderByFechaEmisionDescIdDesc(
                        TipoDestinatario.DONANTE, 501L);
        verifyNoMoreInteractions(repository);
    }

    private Notificacion aviso(Long id, boolean leida, String fecha) {
        var notificacion = new Notificacion();
        notificacion.setId(id);
        notificacion.setTipo(TipoNotificacion.EN_CAMINO);
        notificacion.setTitulo("Donación en camino");
        notificacion.setMensaje("Aviso real");
        notificacion.setFechaEmision(Instant.parse(fecha));
        notificacion.setLeida(leida);
        return notificacion;
    }
}
