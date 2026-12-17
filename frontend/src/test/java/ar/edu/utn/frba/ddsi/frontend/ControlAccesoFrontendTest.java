package ar.edu.utn.frba.ddsi.frontend;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.IncentivosResumenDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.DonacionesEntidadService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoAdminService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoDonanteService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoEntidadService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * Cada rol tiene su propio namespace: /admin, /donante y /entidad-beneficiaria no se comparten, así
 * que un usuario autenticado en uno no puede leer los demás.
 *
 * <p>MockMvc no aplica el filter chain de Spring Security salvo que se le agregue springSecurity(),
 * por eso los tests de páginas no alcanzan a verificar estas reglas.
 */
@SpringBootTest
class ControlAccesoFrontendTest {

    private static final String ADMIN = "/admin/ranking";
    private static final String DONANTE = "/donante/incentivos";
    private static final String ENTIDAD = "/entidad-beneficiaria/notificaciones";
    private static final String CHOFER = "/chofer";

    @Autowired private WebApplicationContext context;

    @MockitoBean private AuthRestClient auth;
    @MockitoBean private DonacionesRestClient donacionesClient;
    @MockitoBean private EntidadesBeneficiariasRestClient entidadesBeneficiariasClient;
    @MockitoBean private EntidadRestClient entidadClient;
    @MockitoBean private IncentivosRestClient incentivosClient;
    @MockitoBean private LogisticaRestClient logisticaClient;
    @MockitoBean private NotificacionesRestClient notificacionesClient;
    @MockitoBean private SeguimientoAdminService seguimientoAdminService;
    @MockitoBean private SeguimientoDonanteService seguimientoDonanteService;
    @MockitoBean private SeguimientoEntidadService seguimientoEntidadService;
    @MockitoBean private DonacionesEntidadService donacionesService;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        stubBackend();
    }

    private void stubBackend() {
        when(auth.obtenerUsuarioActual())
                .thenReturn(new UsuarioDTO(1L, "Alguien", "Uno", "a@b.com", rolActual(), null));
        when(incentivosClient.obtenerRankingMensual(any())).thenReturn(List.of());
        when(incentivosClient.obtenerPeriodosDisponibles()).thenReturn(List.of());
        when(incentivosClient.obtenerProgresoIncentivos(anyLong()))
                .thenReturn(new IncentivosResumenDTO(0, 0, List.of(), List.of()));
        when(notificacionesClient.obtenerNotificacionesPorEntidad(anyLong())).thenReturn(List.of());
        when(notificacionesClient.obtenerNotificacionesPorDonante(anyLong())).thenReturn(List.of());
        when(logisticaClient.obtenerEntregasEntregadas()).thenReturn(List.of());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void administradorPuedeFinalizarRutaConCsrf() throws Exception {
        mvc.perform(post("/admin/logistica/c1/finalizar-ruta").with(csrf()))
                .andExpect(status().is3xxRedirection());
        org.mockito.Mockito.verify(logisticaClient).finalizarRuta("c1");
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void finalizarRutaSinCsrfNoLlamaAlBackend() throws Exception {
        mvc.perform(post("/admin/logistica/c1/finalizar-ruta")).andExpect(status().isForbidden());
        org.mockito.Mockito.verify(logisticaClient, org.mockito.Mockito.never())
                .finalizarRuta(any());
    }

    @Test
    @WithMockUser(roles = "CHOFER")
    void choferNoPuedeFinalizarDesdeElEndpointDeAdministrador() throws Exception {
        mvc.perform(post("/admin/logistica/c1/finalizar-ruta").with(csrf()))
                .andExpect(redirigeAlAccesoDenegado());
        org.mockito.Mockito.verify(logisticaClient, org.mockito.Mockito.never())
                .finalizarRuta(any());
    }

    private RolUsuario rolActual() {
        return RolUsuario.ADMINISTRADOR;
    }

    /** Un rol que no alcanza la sección va a la página de acceso denegado, no a un 403 pelado. */
    private ResultMatcher redirigeAlAccesoDenegado() {
        return result -> {
            String url = result.getResponse().getRedirectedUrl();
            assertNotNull("no hubo redirección", url);
            assertTrue(url.matches("/acceso-denegado\\?ref=ACC-[0-9A-F]{6}"), url);
        };
    }

    /** Sin sesión, el login recibe el motivo para poder explicar qué pasó. */
    private ResultMatcher redirigeAlLogin() {
        return result -> {
            String url = result.getResponse().getRedirectedUrl();
            assertNotNull("no hubo redirección", url);
            assertTrue(url.startsWith("/login?motivo=SESION_REQUERIDA"), url);
        };
    }

    @Test
    void sinSesionLasVistasPrivadasRedirigenAlLogin() throws Exception {
        for (String url : new String[] {ADMIN, DONANTE, ENTIDAD, CHOFER}) {
            mvc.perform(get(url))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirigeAlLogin());
        }
    }

    @Test
    @WithMockUser
    void unAutenticadoSinElRolVaALaPaginaDeAccesoDenegado() throws Exception {
        for (String url : new String[] {ADMIN, DONANTE, ENTIDAD, CHOFER}) {
            mvc.perform(get(url))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirigeAlAccesoDenegado());
        }
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void elAdministradorEntraASuNamespace() throws Exception {
        mvc.perform(get(ADMIN)).andExpect(status().isOk());
        mvc.perform(get(DONANTE)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(ENTIDAD)).andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void elDonanteHumanoEntraSoloADonante() throws Exception {
        mvc.perform(get(DONANTE)).andExpect(status().isOk());
        mvc.perform(get(ADMIN)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(ENTIDAD)).andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "REPRESENTANTE_DONANTE_JURIDICO")
    void elRepresentanteJuridicoEntraAlMismoNamespaceQueElDonante() throws Exception {
        mvc.perform(get(DONANTE)).andExpect(status().isOk());
        mvc.perform(get(ADMIN)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(ENTIDAD)).andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "REPRESENTANTE_ENTIDAD_BENEFICIARIA")
    void laEntidadBeneficiariaEntraSoloASuNamespace() throws Exception {
        mvc.perform(get(ENTIDAD)).andExpect(status().isOk());
        mvc.perform(get(DONANTE)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(ADMIN)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(CHOFER)).andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "CHOFER")
    void elChoferEntraSoloASuPanel() throws Exception {
        mvc.perform(get(CHOFER)).andExpect(status().isOk());
        mvc.perform(get(ADMIN)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(DONANTE)).andExpect(redirigeAlAccesoDenegado());
        mvc.perform(get(ENTIDAD)).andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void laLandingYElLoginQuedanAbiertos() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
    }

    @Test
    void laInfoLegalYLasEntregasEntregadasQuedanAbiertasSinSesion() throws Exception {
        mvc.perform(get("/info-legal")).andExpect(status().isOk());
        mvc.perform(get("/entregas-entregadas")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void unPostSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/admin/deposito/1/vencida")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void unPostConTokenCsrfLlegaAlController() throws Exception {
        mvc.perform(post("/admin/deposito/1/vencida").with(csrf()))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void elLivenessEsPublicoYSoloExponeElEstado() throws Exception {
        mvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    void elLivenessNoAbreLosDemasEndpointsDeActuator() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/actuator/env")).andExpect(status().is3xxRedirection());
    }
}
