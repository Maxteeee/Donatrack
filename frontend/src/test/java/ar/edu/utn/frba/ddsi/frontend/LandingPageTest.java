package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDestacadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EstadisticasDTO;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class LandingPageTest {

    private static final String CARD_ENTREGA = "class=\"dt-landing-entrega-card\"";

    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean DonacionesRestClient donacionesClient;
    @MockitoBean LogisticaRestClient logisticaClient;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc =
                MockMvcBuilders.webAppContextSetup(context)
                        .apply(
                                org.springframework.security.test.web.servlet.setup
                                        .SecurityMockMvcConfigurers.springSecurity())
                        .build();
    }

    @Test
    void elMapaPublicoIncluyeBienesDelLoteConfirmadoSinCredenciales() throws Exception {
        when(donacionesClient.obtenerEstadisticas()).thenReturn(new EstadisticasDTO(0, 0));
        when(donacionesClient.obtenerDonacionesDestacadas()).thenReturn(List.of());
        when(logisticaClient.obtenerEntregasEntregadas())
                .thenReturn(
                        List.of(
                                new EntregaDTO(
                                        "1",
                                        "Comedor",
                                        "Calle 1",
                                        List.of(),
                                        1,
                                        -34.6,
                                        -58.4,
                                        7L,
                                        List.of(10L))));
        when(donacionesClient.obtenerDetallesMapa(List.of(10L)))
                .thenReturn(
                        List.of(
                                new ar.edu.utn.frba.ddsi.frontend.models.dto.MapaEntregasDTO
                                        .Donacion(
                                        10L,
                                        List.of(
                                                new ar.edu.utn.frba.ddsi.frontend.models.dto
                                                        .MapaEntregasDTO.Bien(
                                                        "Arroz",
                                                        "Integral",
                                                        25.0,
                                                        "KILOGRAMOS")))));
        var resultado =
                mvc.perform(get("/"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("dt-mapa-panel")))
                        .andExpect(content().string(not(containsString("X-Internal-Token"))))
                        .andReturn();
        String json = (String) resultado.getModelAndView().getModel().get("entregasMapaJson");
        assertTrue(json.contains("Arroz"));
        assertTrue(json.contains("\"detalleDisponible\":true"));
    }

    @Test
    void laLandingMuestraEstadisticasDestacadasGaleriaYPuntosDelMapa() throws Exception {
        when(donacionesClient.obtenerEstadisticas()).thenReturn(new EstadisticasDTO(3857, 85));
        when(donacionesClient.obtenerDonacionesDestacadas())
                .thenReturn(
                        List.of(
                                new DonacionDestacadaDTO(
                                        "Ropa de invierno para niños",
                                        "Ropa",
                                        "Fundación Los Pinos",
                                        "02/07/2026")));
        when(logisticaClient.obtenerEntregasEntregadas())
                .thenReturn(
                        List.of(
                                entrega(
                                        "1",
                                        "Fundación Los Pinos",
                                        "Av. San Martín 4520",
                                        -34.6,
                                        -58.4),
                                entrega("2", "Comedor San José", "Belgrano 830", null, null)));

        MvcResult resultado =
                mvc.perform(get("/"))
                        .andExpect(status().isOk())
                        .andExpect(model().attribute("estadisticas", new EstadisticasDTO(3857, 85)))
                        .andExpect(content().string(containsString("Donaciones realizadas")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "Aportes entregados, seleccionados por nuestro equipo y registrados en los últimos 30 días.")))
                        .andExpect(content().string(containsString("Ropa de invierno para niños")))
                        .andExpect(content().string(containsString("02/07/2026")))
                        .andExpect(content().string(containsString("Av. San Martín 4520")))
                        .andExpect(content().string(containsString("Belgrano 830")))
                        .andExpect(content().string(containsString("window.donaTrackEntregasMapa")))
                        .andReturn();

        String json = (String) resultado.getModelAndView().getModel().get("entregasMapaJson");
        assertTrue(json.contains("\"latitud\":-34.6"));
        assertFalse(json.contains("Belgrano 830"));
        assertTrue(json.contains("\"sinUbicacion\":1")); // sin coordenadas no va al mapa
    }

    @Test
    void elHeroMuestraLaMascotaEnLaColumnaDerecha() throws Exception {
        when(donacionesClient.obtenerEstadisticas()).thenReturn(new EstadisticasDTO(3857, 85));
        when(donacionesClient.obtenerDonacionesDestacadas()).thenReturn(List.of());
        when(logisticaClient.obtenerEntregasEntregadas()).thenReturn(List.of());

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-landing-hero__aside")))
                .andExpect(content().string(containsString("/images/mascots/robot.svg")))
                .andExpect(content().string(containsString("T-R4CK, la mascota de DonaTrack")));

        mvc.perform(get("/images/mascots/robot.svg"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<svg")));
    }

    @Test
    void lasEntregasEntregadasSePaginaDeACuatro() throws Exception {
        when(logisticaClient.obtenerEntregasEntregadas())
                .thenReturn(
                        List.of(
                                entrega("1", "Entidad 1", "Dirección 1", null, null),
                                entrega("2", "Entidad 2", "Dirección 2", null, null),
                                entrega("3", "Entidad 3", "Dirección 3", null, null),
                                entrega("4", "Entidad 4", "Dirección 4", null, null),
                                entrega("5", "Entidad 5", "Dirección 5", null, null)));

        String primera =
                mvc.perform(get("/entregas-entregadas"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("Entidad 4")))
                        .andExpect(content().string(not(containsString("Entidad 5"))))
                        .andExpect(content().string(containsString("page=1")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertEquals(4, contar(primera, CARD_ENTREGA));

        String segunda =
                mvc.perform(get("/entregas-entregadas").param("page", "1"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("Entidad 5")))
                        .andExpect(content().string(not(containsString("Entidad 1"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertEquals(1, contar(segunda, CARD_ENTREGA));
    }

    @Test
    void siLosBackendsNoRespondenLaPaginaSaleVaciaSinCortarse() throws Exception {
        when(donacionesClient.obtenerEstadisticas())
                .thenThrow(new RestClientException("donaciones caído"));
        when(donacionesClient.obtenerDonacionesDestacadas())
                .thenThrow(new RestClientException("donaciones caído"));
        when(logisticaClient.obtenerEntregasEntregadas())
                .thenThrow(new RestClientException("logística caído"));

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("estadisticas", new EstadisticasDTO(0, 0)))
                .andExpect(model().attribute("entregas", List.of()))
                .andExpect(
                        model().attribute(
                                        "entregasMapaJson",
                                        "{\"destinos\":[],\"sinUbicacion\":0,\"disponible\":false}"))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "No pudimos cargar las donaciones destacadas")))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "Todavía no hay donaciones destacadas este mes"))))
                .andExpect(content().string(containsString("Donaciones realizadas")));

        mvc.perform(get("/entregas-entregadas"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString(CARD_ENTREGA))));
    }

    @Test
    void sinSeleccionMuestraMensajeYEnlacesPublicos() throws Exception {
        when(donacionesClient.obtenerEstadisticas()).thenReturn(new EstadisticasDTO(0, 0));
        when(donacionesClient.obtenerDonacionesDestacadas()).thenReturn(List.of());
        when(logisticaClient.obtenerEntregasEntregadas()).thenReturn(List.of());
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Todavía no hay donaciones destacadas este mes")))
                .andExpect(content().string(containsString("/#galeria")))
                .andExpect(content().string(containsString("/login")))
                .andExpect(content().string(containsString("/registro")))
                .andExpect(content().string(containsString("/info-legal#privacidad")));
        mvc.perform(get("/info-legal")).andExpect(status().isOk());
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/registro")).andExpect(status().isOk());
    }

    private EntregaDTO entrega(
            String id, String entidad, String direccion, Double latitud, Double longitud) {
        return new EntregaDTO(
                id, entidad, direccion, List.of(), 2, latitud, longitud, 7L, List.of());
    }

    private int contar(String html, String fragmento) {
        return html.split(Pattern.quote(fragmento), -1).length - 1;
    }
}
