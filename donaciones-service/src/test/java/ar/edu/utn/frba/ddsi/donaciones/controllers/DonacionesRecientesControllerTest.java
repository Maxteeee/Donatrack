package ar.edu.utn.frba.ddsi.donaciones.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DonacionesRecientesControllerTest {

    @Test
    void exponeLasDonacionesRecientesMapeadas() throws Exception {
        DonacionSegmentadaRepository repositorio = mock(DonacionSegmentadaRepository.class);
        when(repositorio.buscarRecientes(any())).thenReturn(List.of(reciente()));

        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new DonacionesRecientesController(repositorio))
                        .build();

        mvc.perform(get("/donaciones/recientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(5))
                .andExpect(jsonPath("$[0].titulo").value("Ropa de invierno para niños"))
                .andExpect(jsonPath("$[0].categoria").value("Ropa"))
                .andExpect(jsonPath("$[0].entidad").value("Fundación Los Pinos"))
                .andExpect(jsonPath("$[0].fecha").value("2026-07-02"));
    }

    @Test
    void elLimiteSeClampeaEntreUnoYCincuenta() throws Exception {
        DonacionSegmentadaRepository repositorio = mock(DonacionSegmentadaRepository.class);
        when(repositorio.buscarRecientes(any())).thenReturn(List.of());

        MockMvc mvc =
                MockMvcBuilders.standaloneSetup(new DonacionesRecientesController(repositorio))
                        .build();

        mvc.perform(get("/donaciones/recientes")).andExpect(status().isOk());
        mvc.perform(get("/donaciones/recientes").param("limite", "0")).andExpect(status().isOk());
        mvc.perform(get("/donaciones/recientes").param("limite", "999")).andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repositorio, times(3)).buscarRecientes(captor.capture());
        assertEquals(
                List.of(10, 1, 50),
                captor.getAllValues().stream().map(Pageable::getPageSize).toList());
    }

    private DonacionSegmentada reciente() {
        Categoria categoria = new Categoria("Ropa");
        SubCategoria subCategoria = new SubCategoria();
        subCategoria.setNombre("Abrigos");
        subCategoria.setCategoria(categoria);

        DonacionCargada origen = new DonacionCargada();
        origen.setDescripcion("Ropa de invierno para niños");

        EntidadBeneficiaria entidad =
                new EntidadBeneficiaria(
                        "Fundación Los Pinos",
                        null,
                        null,
                        List.of(),
                        TipoEntidadBeneficiaria.COMEDOR);

        DonacionSegmentada donacion = new DonacionSegmentada();
        donacion.setId(5L);
        donacion.setFecha(LocalDate.of(2026, 7, 2));
        donacion.setDonacionOrigen(origen);
        donacion.setSubCategoria(subCategoria);
        donacion.setEntidadAsignada(entidad);
        return donacion;
    }
}
