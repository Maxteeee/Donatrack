package ar.edu.utn.frba.ddsi.donaciones.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoPaginaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoSegmentoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.DonacionEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoPeriodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaPortalService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EntidadBeneficiariaPortalControllerTest {

    private final EntidadBeneficiariaPortalService service =
            mock(EntidadBeneficiariaPortalService.class);
    private final MockMvc mvc =
            MockMvcBuilders.standaloneSetup(new EntidadBeneficiariaPortalController(service))
                    .setControllerAdvice(new GlobalExceptionHandler())
                    .build();

    @Test
    void exponeNecesidadesYDonacionesDeLaEntidad() throws Exception {
        when(service.listarNecesidades(3L))
                .thenReturn(
                        List.of(
                                new NecesidadEntidadResponseDTO(
                                        10L,
                                        "Alimentos",
                                        "Arroz",
                                        UnidadMedida.KILOGRAMOS,
                                        TipoNecesidad.RECURRENTE,
                                        "Arroz para el comedor",
                                        100,
                                        40,
                                        LocalDate.of(2026, 1, 1),
                                        false,
                                        TipoPeriodo.SEMANA,
                                        1,
                                        60,
                                        100,
                                        LocalDate.of(2026, 1, 1),
                                        LocalDate.of(2026, 1, 8))));
        when(service.listarDonaciones(3L))
                .thenReturn(
                        List.of(
                                new DonacionEntidadResponseDTO(
                                        20L,
                                        "Campaña",
                                        "Alimentos",
                                        "Arroz",
                                        "EnTraslado",
                                        "Ana Pérez",
                                        12.5,
                                        UnidadMedida.KILOGRAMOS,
                                        LocalDate.of(2026, 8, 30),
                                        LocalDateTime.of(2026, 9, 5, 9, 30))));

        mvc.perform(get("/entidades-beneficiarias/3/necesidades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].tipo").value("RECURRENTE"))
                .andExpect(jsonPath("$[0].unidad").value("KILOGRAMOS"))
                .andExpect(jsonPath("$[0].cantidadRecibida").value(40.0))
                .andExpect(jsonPath("$[0].periodoTipo").value("SEMANA"))
                .andExpect(jsonPath("$[0].cantidadAsignada").value(60.0))
                .andExpect(jsonPath("$[0].cantidadObjetivoEtapa").value(100.0))
                .andExpect(jsonPath("$[0].fechaInicioEtapa").value("2026-01-01"))
                .andExpect(jsonPath("$[0].fechaFinEtapa").value("2026-01-08"));
        mvc.perform(get("/entidades-beneficiarias/3/donaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20))
                .andExpect(jsonPath("$[0].estado").value("EnTraslado"))
                .andExpect(jsonPath("$[0].donante").value("Ana Pérez"))
                .andExpect(jsonPath("$[0].cantidad").value(12.5));
    }

    @Test
    void exponeSeguimientoConElMismoContratoQueElDelDonante() throws Exception {
        when(service.obtenerTraslados(3L))
                .thenReturn(List.of(new SeguimientoSegmentoDTO(20L, "Arroz", 3L, "Comedor Sur")));
        when(service.obtenerEventos(3L, "abc"))
                .thenReturn(new SeguimientoPaginaDTO(List.of(), null, false));

        mvc.perform(get("/entidades-beneficiarias/3/seguimiento"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].entidadId").value(3))
                .andExpect(jsonPath("$[0].entidadNombre").value("Comedor Sur"));
        mvc.perform(get("/entidades-beneficiarias/3/seguimiento/eventos").param("cursor", "abc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hayMas").value(false));

        verify(service).obtenerEventos(3L, "abc");
    }

    @Test
    void entidadInexistenteRespondeNotFound() throws Exception {
        when(service.listarDonaciones(99L))
                .thenThrow(new NotFoundException("Entidad beneficiaria no encontrada"));

        mvc.perform(get("/entidades-beneficiarias/99/donaciones"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("not_found"));
    }
}
