package ar.edu.utn.frba.ddsi.incentivos.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.incentivos.dto.responses.*;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.EstadoMision;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosResumenService;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class IncentivosResumenControllerTest {

    @Test
    void exponeContratoCompletoPorIdDeDonante() throws Exception {
        IncentivosResumenService service = mock(IncentivosResumenService.class);
        when(service.obtenerResumen(7L))
                .thenReturn(
                        new IncentivosResumenResponseDTO(
                                1,
                                2,
                                List.of(
                                        new MisionProgresoResponseDTO(
                                                10L,
                                                "Entregas",
                                                "Cinco entregas",
                                                "Solidario",
                                                2,
                                                5,
                                                EstadoMision.EN_CURSO,
                                                false),
                                        new MisionProgresoResponseDTO(
                                                11L,
                                                "Futura",
                                                "Próximo logro",
                                                "Constante",
                                                0,
                                                3,
                                                EstadoMision.PENDIENTE,
                                                true)),
                                List.of(
                                        new InsigniaProgresoResponseDTO(
                                                20L,
                                                "uno.svg",
                                                "Solidario",
                                                true,
                                                LocalDate.of(2026, 10, 10)))));

        mvc(service)
                .perform(get("/incentivos/7/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insigniasGanadas").value(1))
                .andExpect(jsonPath("$.insigniasTotales").value(2))
                .andExpect(jsonPath("$.misiones[0].misionId").value(10))
                .andExpect(jsonPath("$.misiones[0].cantidadActual").value(2))
                .andExpect(jsonPath("$.misiones[0].cantidadObjetivo").value(5))
                .andExpect(jsonPath("$.misiones[0].estado").value("EN_CURSO"))
                .andExpect(jsonPath("$.misiones[1].futura").value(true))
                .andExpect(jsonPath("$.insignias[0].ganada").value(true))
                .andExpect(jsonPath("$.insignias[0].fechaGanada").value("2026-10-10"))
                .andExpect(jsonPath("$.puntos").doesNotExist());
        verify(service).obtenerResumen(7L);
    }

    @Test
    void diferenciaCatalogoVacioDePerfilInexistenteConAmbosAdvice() throws Exception {
        IncentivosResumenService service = mock(IncentivosResumenService.class);
        when(service.obtenerResumen(7L))
                .thenReturn(new IncentivosResumenResponseDTO(0, 0, List.of(), List.of()));
        when(service.obtenerResumen(99L)).thenThrow(new PerfilNotFoundException(99L));
        MockMvc mvc = mvc(service);

        mvc.perform(get("/incentivos/7/resumen"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.misiones").isEmpty())
                .andExpect(jsonPath("$.insignias").isEmpty());
        mvc.perform(get("/incentivos/99/resumen"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.error").exists());
    }

    private MockMvc mvc(IncentivosResumenService service) {
        return MockMvcBuilders.standaloneSetup(
                        new PerfilController(mock(PerfilService.class), service))
                .setControllerAdvice(
                        new ar.edu.utn.frba.ddsi.incentivos.exceptions.GlobalExceptionHandler(),
                        new ar.edu.utn.frba.ddsi.incentivos.controllers.advice
                                .GlobalExceptionHandler())
                .build();
    }
}
