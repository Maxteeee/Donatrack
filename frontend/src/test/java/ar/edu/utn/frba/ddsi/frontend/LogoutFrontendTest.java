package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.config.SessionConstants;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EstadisticasDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.IncentivosResumenDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * El logout es un POST con token CSRF: el LogoutFilter de Spring Security con CSRF habilitado solo
 * matchea POST /logout, así que un GET (lo que daría un <a href>) no cierra la sesión. Estos tests
 * fijan ese contrato y verifican que el form de la sidebar llegue al usuario y revoque el refresh
 * token contra el servicio de autenticación.
 */
@SpringBootTest
class LogoutFrontendTest {

    @Autowired private WebApplicationContext context;

    @MockitoBean private AuthRestClient auth;
    @MockitoBean private IncentivosRestClient incentivosClient;
    @MockitoBean private DonacionesRestClient donacionesClient;
    @MockitoBean private LogisticaRestClient logisticaClient;
    @MockitoBean private PerfilActualService perfilActualService;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Juan",
                                "Donante",
                                "donante@ejemplo.com",
                                RolUsuario.DONANTE_HUMANO,
                                null));
        when(perfilActualService.donanteActualId()).thenReturn(Optional.of(1L));
        when(incentivosClient.obtenerProgresoIncentivos(anyLong()))
                .thenReturn(new IncentivosResumenDTO(0, 0, List.of(), List.of()));
        when(donacionesClient.obtenerEstadisticas()).thenReturn(new EstadisticasDTO(0, 0));
        when(donacionesClient.obtenerDonacionesDestacadas()).thenReturn(List.of());
        when(logisticaClient.obtenerEntregasEntregadas()).thenReturn(List.of());
    }

    @Test
    void unPostSinTokenCsrfSeRechaza() throws Exception {
        mvc.perform(post("/logout")).andExpect(status().isForbidden());
    }

    @Test
    void logoutConTokenCsrfRedirigeAlLogin() throws Exception {
        mvc.perform(post("/logout").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    void logoutRevocaElRefreshTokenEnElServicioDeAutenticacion() throws Exception {
        mvc.perform(
                        post("/logout")
                                .sessionAttr(
                                        SessionConstants.REFRESH_TOKEN, "refresh-token-de-prueba")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection());

        verify(auth).logout("refresh-token-de-prueba");
    }

    @Test
    void unGetNoDesloguea() throws Exception {
        // Un <a href="/logout"> es un GET: pasa el permitAll pero no hay handler, así que da 404.
        mvc.perform(get("/logout")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void laSidebarExponeElFormDeLogout() throws Exception {
        mvc.perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/logout\"")))
                .andExpect(content().string(containsString("method=\"post\"")))
                .andExpect(content().string(containsString("Cerrar sesión")))
                .andExpect(content().string(containsString("name=\"_csrf\"")));
    }

    @Test
    void laLandingSinSesionNoMuestraElLogout() throws Exception {
        when(auth.obtenerUsuarioActual()).thenReturn(null);

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/logout"))));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void conSesionSeRenderizaElModalDeConfirmacionUnaSolaVez() throws Exception {
        String html =
                mvc.perform(get("/donante/incentivos"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertEquals(
                1, occurrences(html, "id=\"dtLogoutModal\""), "El modal debe ser único en el DOM");
        assertTrue(html.contains("data-confirmar-logout-aceptar"));
        assertTrue(html.contains("Cerrar sesión"));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void elModalDeLogoutMuestraLaMascotaPreocupada() throws Exception {
        String html =
                mvc.perform(get("/donante/incentivos"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertTrue(
                html.contains("/images/mascots/robot-preocupado.svg"),
                "El modal debe mostrar la mascota preocupada");
        assertTrue(html.contains("T-R4CK con cara de preocupación"));

        mvc.perform(get("/images/mascots/robot-preocupado.svg"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<svg")));
    }

    @Test
    void sinSesionNoSeRenderizaElModalDeConfirmacion() throws Exception {
        when(auth.obtenerUsuarioActual()).thenReturn(null);

        String html =
                mvc.perform(get("/"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertFalse(html.contains("dtLogoutModal"));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void elBotonDeLogoutNoEsSubmitParaQueNoSeEnvieSinConfirmar() throws Exception {
        // El botón abre el modal; el envío lo dispara el JS. Si fuera submit, el form se enviaría
        // sin preguntar y el modal no serviría de nada.
        mvc.perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        not(
                                                containsString(
                                                        "type=\"submit\" dt-sidebar-menu__link"))))
                .andExpect(content().string(containsString("aria-haspopup=\"dialog\"")));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void laPaginaPublicaConSesionTraeElModalYSuScript() throws Exception {
        // El navbar de las páginas públicas también renderiza el logout en el offcanvas mobile. Si
        // el modal o el script no llegaran, ese botón queda muerto (el form ya no se envía solo).
        String html =
                mvc.perform(get("/"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertEquals(
                1,
                occurrences(html, "id=\"dtLogoutModal\""),
                "El modal debe existir también en las páginas públicas");
        assertTrue(html.contains("/js/interacciones.js"), "El script del modal debe estar cargado");
    }

    private int occurrences(String texto, String aguja) {
        int total = 0;
        int desde = texto.indexOf(aguja);
        while (desde >= 0) {
            total++;
            desde = texto.indexOf(aguja, desde + aguja.length());
        }
        return total;
    }
}
