package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoMapaDTO;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoAdminService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class AdminLogisticaPageTest {

    @Autowired private WebApplicationContext context;
    @MockitoBean private LogisticaRestClient logistica;
    @MockitoBean private SeguimientoAdminService seguimiento;

    @Test
    void accionesDistinguenRutaAsignadaIniciadaYCamionDisponible() throws Exception {
        var asignado =
                new ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO(
                        "asignado", "AA111AA", 10.0, 2.0, 500.0, null, true, false);
        var iniciado =
                new ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO(
                        "iniciado", "BB222BB", 10.0, 2.0, 500.0, null, true, true);
        var disponible =
                new ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO(
                        "disponible", "CC333CC", 10.0, 2.0, 500.0, null, false, false);
        var flota = List.of(asignado, iniciado, disponible);
        when(logistica.obtenerCamiones()).thenReturn(flota);
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        when(seguimiento.obtener(flota))
                .thenReturn(new SeguimientoMapaDTO(List.of(), List.of(), 0, true, List.of(), null));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(
                        content().string(containsString("/admin/logistica/asignado/iniciar-ruta")))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "/admin/logistica/asignado/finalizar-ruta"))))
                .andExpect(
                        content()
                                .string(containsString("/admin/logistica/iniciado/finalizar-ruta")))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "/admin/logistica/iniciado/iniciar-ruta"))))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "/admin/logistica/disponible/iniciar-ruta"))))
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "/admin/logistica/disponible/finalizar-ruta"))))
                .andExpect(
                        content().string(containsString("/admin/logistica/disponible/administrar")))
                .andExpect(content().string(containsString("data-bs-target=\"#carga-asignado\"")))
                .andExpect(content().string(containsString("data-bs-target=\"#carga-iniciado\"")));
    }

    @Test
    void finalizarDelegaYRedirigeConExito() throws Exception {
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(post("/admin/logistica/c1/finalizar-ruta"))
                .andExpect(redirectedUrl("/admin/logistica"))
                .andExpect(
                        flash().attribute(
                                        "mensajeExito",
                                        "Ruta finalizada. El camión quedó disponible."))
                .andExpect(flash().attributeCount(1));
        org.mockito.Mockito.verify(logistica).finalizarRuta("c1");
    }

    @Test
    void falloAlFinalizarRedirigeConErrorSinAnunciarExito() throws Exception {
        org.mockito.Mockito.doThrow(
                        new org.springframework.web.client.RestClientException("offline"))
                .when(logistica)
                .finalizarRuta("c1");
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(post("/admin/logistica/c1/finalizar-ruta"))
                .andExpect(redirectedUrl("/admin/logistica"))
                .andExpect(
                        flash().attribute(
                                        "mensajeError", "No se pudo finalizar la ruta del camión."))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    void laTablaConservaDisponiblesYElMapaComparteLaFlotaInicial() throws Exception {
        var enRuta =
                new ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO(
                        "c1", "AA123BB", 10.0, 2.0, 500.0, true);
        var disponible =
                new ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO(
                        "c2", "CC456DD", 10.0, 2.0, 500.0, false);
        var flota = List.of(enRuta, disponible);
        when(logistica.obtenerCamiones()).thenReturn(flota);
        var entregaIncompleta =
                new LogisticaRestClient.EntregaCamion(1L, "c1", "EN_TRASLADO", null, List.of());
        when(logistica.obtenerEntregasPorCamion())
                .thenReturn(Map.of("c1", List.of(entregaIncompleta)));
        var camion =
                new SeguimientoMapaDTO.Camion(
                        "c1", "AA123BB", List.of(), List.of(), null, null, null);
        when(seguimiento.obtener(flota))
                .thenReturn(
                        new SeguimientoMapaDTO(
                                List.of(camion), List.of(), 1, true, List.of(), null));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AA123BB")))
                .andExpect(content().string(containsString("CC456DD")))
                .andExpect(content().string(containsString("Destino no identificado")))
                .andExpect(content().string(containsString("/admin/logistica/c2/administrar")));
        org.mockito.Mockito.verify(seguimiento).obtener(flota);
    }

    @Test
    void formularioDeCamionPermiteAsignarChofer() throws Exception {
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica/nuevo"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ID de usuario del chofer")))
                .andExpect(content().string(containsString("name=\"choferId\"")));
    }

    @Test
    void guardarCamionConservaElChoferElegidoEnElFormulario() throws Exception {
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(
                        post("/admin/logistica/nuevo")
                                .param("patente", "TEST-005")
                                .param("volumen", "12")
                                .param("altura", "3")
                                .param("capacidadCarga", "800")
                                .param("choferId", "9001"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/logistica"));

        org.mockito.Mockito.verify(logistica)
                .crearCamion(argThat(form -> "9001".equals(form.getChoferId())));
    }

    @Test
    void endpointConservaContratoYAdmiteCamionSinEntregasNiPosicion() throws Exception {
        var camion =
                new SeguimientoMapaDTO.Camion(
                        "c1", "AA123BB", List.of(), List.of(), null, null, null);
        when(seguimiento.obtener())
                .thenReturn(
                        new SeguimientoMapaDTO(
                                List.of(camion), List.of(), 0, true, List.of(), null));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica/mapa/datos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camiones.length()").value(1))
                .andExpect(jsonPath("$.camiones[0].patente").value("AA123BB"))
                .andExpect(jsonPath("$.camiones[0].latitud").isEmpty())
                .andExpect(jsonPath("$.entregasActivas").value(0))
                .andExpect(jsonPath("$.logisticaDisponible").value(true));
    }

    @Test
    void falloDeCargaNoImpideMostrarElSeguimiento() throws Exception {
        when(logistica.obtenerCamiones()).thenReturn(List.of());
        when(logistica.obtenerEntregasPorCamion())
                .thenThrow(new org.springframework.web.client.RestClientException("offline"));
        when(seguimiento.obtener(List.of()))
                .thenReturn(new SeguimientoMapaDTO(List.of(), List.of(), 0, true, List.of(), null));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("entregasDisponibles", false))
                .andExpect(content().string(containsString("seguimiento-flota")));
    }

    @Test
    void falloDeFlotaMuestraElEstadoDeErrorSinRomperLaPagina() throws Exception {
        when(logistica.obtenerCamiones())
                .thenThrow(new org.springframework.web.client.RestClientException("offline"));
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "No se pudo consultar el seguimiento de la flota.")));
    }

    @Test
    void laPaginaIncluyeElMapaCompartidoSinTextosDeActualizacion() throws Exception {
        when(logistica.obtenerCamiones()).thenReturn(List.of());
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        when(seguimiento.obtener(List.of()))
                .thenReturn(new SeguimientoMapaDTO(List.of(), List.of(), 0, true, List.of(), null));

        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"seguimiento-mapa\"")))
                .andExpect(content().string(containsString("data-modo=\"admin\"")))
                .andExpect(content().string(containsString("id=\"seguimiento-flota\"")))
                .andExpect(content().string(containsString("id=\"seguimiento-contador-en-ruta\"")))
                .andExpect(content().string(containsString("/admin/logistica/mapa")))
                .andExpect(content().string(containsString("/js/mapa-seguimiento.js")))
                .andExpect(content().string(not(containsString("seguimiento-timeline"))))
                .andExpect(content().string(not(containsString("Última actualización"))));
    }

    @Test
    void siElSeguimientoFallaLaPaginaSigueCargando() throws Exception {
        when(logistica.obtenerCamiones()).thenReturn(List.of());
        when(logistica.obtenerEntregasPorCamion()).thenReturn(Map.of());
        when(seguimiento.obtener(List.of())).thenThrow(new IllegalStateException("caído"));

        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/admin/logistica"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "No se pudo consultar el seguimiento de la flota.")));
    }
}
