package ar.edu.utn.frba.ddsi.donaciones.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EntidadBeneficiariaLecturaControllerTest {

    @Test
    void listadoYDetalleExponenElMismoContratoGeneralDeEntidad() throws Exception {
        EntidadBeneficiariaService service = mock(EntidadBeneficiariaService.class);
        var respuesta =
                new EntidadBeneficiariaNecesidadesResponseDTO(
                        7L,
                        "Comedor Sur",
                        3L,
                        List.of(
                                new NecesidadActivaResponseDTO(
                                        10L, "Alimentos", "Arroz", "Arroz para el comedor")));
        when(service.listarConNecesidadesActivas()).thenReturn(List.of(respuesta));
        when(service.buscarConNecesidadesActivas(7L)).thenReturn(respuesta);
        MockMvc mvc = mvc(service);

        mvc.perform(get("/entidades-beneficiarias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].donacionesTotales").value(3))
                .andExpect(jsonPath("$[0].necesidadesActivas[0].categoria").value("Alimentos"));
        mvc.perform(get("/entidades-beneficiarias/7/necesidades-activas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razonSocial").value("Comedor Sur"))
                .andExpect(jsonPath("$.necesidadesActivas[0].subcategoria").value("Arroz"));
    }

    @Test
    void distingueListadoVacioDetalleSinNecesidadesYEntidadInexistente() throws Exception {
        EntidadBeneficiariaService service = mock(EntidadBeneficiariaService.class);
        when(service.listarConNecesidadesActivas()).thenReturn(List.of());
        when(service.buscarConNecesidadesActivas(7L))
                .thenReturn(
                        new EntidadBeneficiariaNecesidadesResponseDTO(
                                7L, "Comedor Sur", 0, List.of()));
        when(service.buscarConNecesidadesActivas(99L))
                .thenThrow(new NotFoundException("Entidad no encontrada"));
        MockMvc mvc = mvc(service);

        mvc.perform(get("/entidades-beneficiarias"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        mvc.perform(get("/entidades-beneficiarias/7/necesidades-activas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.necesidadesActivas").isEmpty());
        mvc.perform(get("/entidades-beneficiarias/99/necesidades-activas"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"));
    }

    private MockMvc mvc(EntidadBeneficiariaService service) {
        return MockMvcBuilders.standaloneSetup(new EntidadBeneficiariaController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }
}
