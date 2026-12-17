package ar.edu.utn.frba.ddsi.donaciones.controllers;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDonanteResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionSegmentadaService;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DonanteDonacionesControllerTest {

    @Test
    void exponeLaListaDeDonacionesSegmentadasDelDonante() throws Exception {
        DonacionSegmentadaService donaciones = mock(DonacionSegmentadaService.class);
        when(donaciones.listarPorDonante(1L))
                .thenReturn(
                        List.of(
                                new DonacionDonanteResponseDTO(
                                        10L,
                                        "Abrigos",
                                        "Ropa",
                                        "EnTraslado",
                                        null,
                                        LocalDate.of(2026, 7, 2))));
        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(
                                new DonanteController(
                                        mock(DonanteService.class),
                                        donaciones,
                                        mock(
                                                ar.edu.utn.frba.ddsi.donaciones.services
                                                        .ImportacionDonantesService.class)))
                        .build();

        mvc.perform(get("/donantes/1/donaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].estado").value("EnTraslado"))
                .andExpect(jsonPath("$[0].entidadDestino").isEmpty());

        verify(donaciones).listarPorDonante(1L);
    }
}
