package ar.edu.utn.frba.ddsi.donaciones.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.CambioEstadoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionCargadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionSegmentadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.controllers.advice.GlobalExceptionHandler;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionCargadaService;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

/** Recorre HTTP, validación, servicio y dominio; los repositorios y las integraciones son mocks. */
class AltaDonacionValidacionTest {
    private final DonanteRepository donantes = mock(DonanteRepository.class);
    private final SubcategoriasRepository subcategorias = mock(SubcategoriasRepository.class);
    private final DonacionCargadaRepository donaciones = mock(DonacionCargadaRepository.class);
    private final DonacionSegmentadaRepository segmentos = mock(DonacionSegmentadaRepository.class);
    private final IncentivosPort incentivos = mock(IncentivosPort.class);
    private final ObjectMapper json = new ObjectMapper();
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        var mapper =
                new DonacionCargadaMapper(
                        new DonacionSegmentadaMapper(mock(CambioEstadoMapper.class)));
        var servicio =
                new DonacionCargadaService(
                        donaciones,
                        new Segmentador(),
                        mapper,
                        donantes,
                        segmentos,
                        subcategorias,
                        incentivos);
        mvc =
                MockMvcBuilders.standaloneSetup(new DonacionCargadaController(servicio))
                        .setControllerAdvice(new GlobalExceptionHandler())
                        .build();
        when(donantes.buscarPorId(1L)).thenReturn(Optional.of(mock(Donante.class)));
        when(subcategorias.buscarPorId(2L))
                .thenReturn(
                        Optional.of(
                                new SubCategoria(
                                        "Leche",
                                        new Categoria("Alimentos"),
                                        TipoBien.PERECEDERO,
                                        UnidadMedida.LITROS)));
    }

    @Test
    void devuelveTodosLosCamposInvalidosDelSegundoBienSinInvocarElServicio() throws Exception {
        var bien = bien();
        bien.put("nombre", "  ");
        bien.put("descripcion", "");
        bien.put("cantidad", -1);
        bien.put("pesoKg", 0);
        bien.put("volumenM3", 0);
        bien.put("subCategoriaId", null);
        mvc.perform(
                        post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(pedido(bien)))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].nombre']")
                                .value("El nombre del bien es obligatorio"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].descripcion']")
                                .value("La descripción es obligatoria"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].cantidad']")
                                .value("La cantidad debe ser mayor a 0"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].pesoKg']")
                                .value("El peso debe ser mayor a 0"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].volumenM3']")
                                .value("El volumen debe ser mayor a 0"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].subCategoriaId']")
                                .value("Seleccioná una subcategoría"));
        verifyNoInteractions(donantes, subcategorias, donaciones, segmentos, incentivos);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void fechaAusenteOVencidaIdentificaElSegundoBienYNoGuardaNada(boolean ausente)
            throws Exception {
        var bien = bien();
        if (ausente) bien.remove("fechaVencimiento");
        else bien.put("fechaVencimiento", LocalDate.now().minusDays(1).toString());
        mvc.perform(
                        post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(pedido(bien)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error").value("business_rule_violation"))
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].fechaVencimiento']")
                                .value(
                                        ausente
                                                ? "Indicá la fecha de vencimiento del bien"
                                                : "La fecha de vencimiento no puede ser anterior a hoy"));
        verifyNoInteractions(donaciones, segmentos, incentivos);
        verify(donantes, never()).guardar(any());
    }

    @Test
    void subcategoriaInexistenteMantiene404EIdentificaElCampoSinGuardar() throws Exception {
        var bien = bien();
        bien.put("subCategoriaId", 999);
        mvc.perform(
                        post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(pedido(bien)))
                .andExpect(status().isNotFound())
                .andExpect(
                        jsonPath("$.fieldErrors['bienes[1].subCategoriaId']")
                                .value(
                                        "La subcategoría seleccionada ya no está disponible. Elegí otra"));
        verifyNoInteractions(donaciones, segmentos, incentivos);
    }

    @Test
    void listaVaciaSeRechazaCon400() throws Exception {
        mvc.perform(
                        post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"donanteId\":1,\"descripcion\":\"Campaña\",\"bienes\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.bienes").value("Cargá al menos un bien"));
        verifyNoInteractions(donantes, donaciones, segmentos, incentivos);
    }

    @Test
    void vencimientoHoyPermiteRegistrarYSegmentar() throws Exception {
        when(donaciones.guardar(any()))
                .thenAnswer(
                        invocacion -> {
                            DonacionCargada donacion = invocacion.getArgument(0);
                            donacion.setId(10L);
                            return donacion;
                        });
        mvc.perform(
                        post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(pedido(bien())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10));
        verify(segmentos).guardar(any());
        verify(incentivos).enviarNuevaDonacion(eq(1L), any());
    }

    private Map<String, Object> bien() {
        var bien = new LinkedHashMap<String, Object>();
        bien.put("nombre", "Leche");
        bien.put("descripcion", "Leche entera");
        bien.put("cantidad", 2);
        bien.put("pesoKg", 1);
        bien.put("volumenM3", 0.001);
        bien.put("subCategoriaId", 2);
        bien.put("fechaVencimiento", LocalDate.now().toString());
        return bien;
    }

    private String pedido(Map<String, Object> segundoBien) {
        return json.writeValueAsString(
                Map.of(
                        "donanteId",
                        1,
                        "descripcion",
                        "Campaña",
                        "bienes",
                        List.of(bien(), segundoBien)));
    }
}
