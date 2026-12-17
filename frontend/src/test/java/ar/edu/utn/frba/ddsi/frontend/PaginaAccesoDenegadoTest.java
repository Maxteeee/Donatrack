package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthIntegrationException;
import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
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
 * Página de acceso denegado y mensajes de sesión.
 *
 * <p>Se verifica que la página sea útil (mascota, explicación y acciones) y que no filtre datos
 * internos del sistema: ni el rol real, ni la ruta que se intentó abrir, ni detalles técnicos.
 */
@SpringBootTest
class PaginaAccesoDenegadoTest {

    private static final String RUTA_PROHIBIDA = "/admin/ranking";

    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual()).thenReturn(donanteHumano());
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void sinPermisosVaALaPaginaDeAccesoDenegado() throws Exception {
        mvc.perform(get(RUTA_PROHIBIDA))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirigeAlAccesoDenegado());
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void laPaginaMuestraLaMascotaLaExplicacionYLasAcciones() throws Exception {
        mvc.perform(get("/acceso-denegado"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/images/mascots/robot-preocupado.svg")))
                .andExpect(content().string(containsString("T-R4CK, la mascota de DonaTrack")))
                .andExpect(
                        content().string(containsString("No tenés permisos para ver esta sección")))
                .andExpect(content().string(containsString("Ir a mi inicio")))
                .andExpect(content().string(containsString("/donante/mis-donaciones")))
                .andExpect(content().string(containsString("Cambiar de cuenta")));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void laPaginaNoMuestraDatosInternosDelSistema() throws Exception {
        String html =
                mvc.perform(get("/acceso-denegado"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertThat(html, not(containsString(RUTA_PROHIBIDA)));
        assertThat(html, not(containsString("ADMINISTRADOR")));
        assertThat(html, not(containsString("REPRESENTANTE_ENTIDAD_BENEFICIARIA")));
        assertThat(html, not(containsString("java.lang")));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void laPaginaMuestraElCodigoDeReferenciaSoloSiTieneElFormatoEsperado() throws Exception {
        mvc.perform(get("/acceso-denegado").param("ref", "ACC-1A2B3C"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ACC-1A2B3C")));

        mvc.perform(get("/acceso-denegado").param("ref", "no-es-un-codigo"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("no-es-un-codigo"))))
                .andExpect(content().string(not(containsString("Referencia:"))));
    }

    @Test
    void sinSesionLaPaginaDeAccesoDenegadoMandaAlLogin() throws Exception {
        mvc.perform(get("/acceso-denegado"))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        redirectedUrl(
                                "/login?motivo=SESION_REQUERIDA&redirect=%2Facceso-denegado"));
    }

    @Test
    void sinSesionUnaVistaPrivadaMandaAlLoginDiciendoQueFaltaIniciarSesion() throws Exception {
        mvc.perform(get(RUTA_PROHIBIDA))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        redirectedUrl(
                                "/login?motivo=SESION_REQUERIDA&redirect=%2Fadmin%2Franking"));
    }

    @Test
    void elLoginDistingueSesionNoIniciadaDeSesionVencida() throws Exception {
        when(auth.obtenerUsuarioActual()).thenReturn(null);

        mvc.perform(get("/login").param("motivo", "SESION_REQUERIDA"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Esta sección es privada")))
                .andExpect(content().string(not(containsString("expiró por inactividad"))));

        mvc.perform(get("/login").param("motivo", "SESION_VENCIDA"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("expiró por inactividad")))
                .andExpect(content().string(not(containsString("Esta sección es privada"))));
    }

    @Test
    void elLoginIgnoraUnMotivoInventado() throws Exception {
        when(auth.obtenerUsuarioActual()).thenReturn(null);

        mvc.perform(get("/login").param("motivo", "MOTIVO_INVENTADO"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("dt-auth-alert--warning"))));
    }

    @Test
    void despuesDeIniciarSesionElUsuarioVuelveASuSeccionPermitida() throws Exception {
        when(auth.iniciarSesion(any()))
                .thenReturn(
                        new AuthResponseDTO(
                                "access-token", "refresh-token", 3600L, donanteHumano()));

        mvc.perform(
                        post("/login")
                                .param("email", "ana@donatrack.org.ar")
                                .param("contrasenia", "Clave123")
                                .param("redirect", "/donante/incentivos")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante/incentivos"));
    }

    @Test
    void despuesDeIniciarSesionNoSeRedirigeAUnSitioExternoNiAOtraSeccion() throws Exception {
        when(auth.iniciarSesion(any()))
                .thenReturn(
                        new AuthResponseDTO(
                                "access-token", "refresh-token", 3600L, donanteHumano()));

        mvc.perform(
                        post("/login")
                                .param("email", "ana@donatrack.org.ar")
                                .param("contrasenia", "Clave123")
                                .param("redirect", "https://sitio-externo.example/robo")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante/mis-donaciones"));

        mvc.perform(
                        post("/login")
                                .param("email", "ana@donatrack.org.ar")
                                .param("contrasenia", "Clave123")
                                .param("redirect", "/admin/ranking")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante/mis-donaciones"));
    }

    @Test
    void siElLoginFallaSeConservaElDestinoParaElReintento() throws Exception {
        when(auth.iniciarSesion(any()))
                .thenThrow(
                        new AuthIntegrationException("El correo o la contraseña no son correctos"));

        mvc.perform(
                        post("/login")
                                .param("email", "ana@donatrack.org.ar")
                                .param("contrasena", "Clave123")
                                .param("redirect", "/donante/incentivos")
                                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attribute("redirect", "/donante/incentivos"));
    }

    private UsuarioDTO donanteHumano() {
        return new UsuarioDTO(
                7L, "Ana", "Pérez", "ana@donatrack.org.ar", RolUsuario.DONANTE_HUMANO, null);
    }

    /** Sin permiso, el usuario va a la página de acceso denegado con un código de referencia. */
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
}
