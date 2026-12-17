package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class ChoferPageTest {

    private static final long CHOFER_ID = 9001L;
    private static final String CHOFER_EMAIL = "chofer-flujo5@donatrack.test";

    @Autowired private WebApplicationContext context;
    @MockitoBean private AuthRestClient auth;
    @MockitoBean private LogisticaRestClient logistica;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                CHOFER_ID,
                                "Chofer",
                                "Prueba",
                                CHOFER_EMAIL,
                                RolUsuario.CHOFER,
                                null));
    }

    @Test
    @WithMockUser(roles = "CHOFER")
    void muestraElRecorridoListoYPermiteIniciarlo() throws Exception {
        when(logistica.obtenerCamionDeChofer(CHOFER_ID))
                .thenReturn(
                        new CamionDTO(
                                "camion-prueba",
                                "TEST-005",
                                12.0,
                                3.0,
                                800.0,
                                Long.toString(CHOFER_ID),
                                true,
                                false));

        mvc.perform(get("/chofer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Camión TEST-005")))
                .andExpect(content().string(containsString("Estado: Listo para iniciar")))
                .andExpect(content().string(containsString("/chofer/iniciar-ruta")))
                .andExpect(content().string(containsString("Iniciar recorrido")));
    }

    @Test
    @WithMockUser(roles = "CHOFER")
    void iniciarRecorridoInvocaElServicioParaElChoferAutenticado() throws Exception {
        mvc.perform(post("/chofer/iniciar-ruta").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/chofer"))
                .andExpect(flash().attribute("mensaje", "Recorrido iniciado correctamente."));

        verify(logistica).iniciarRutaDeChofer(CHOFER_ID);
    }

    @Test
    @WithMockUser(roles = "CHOFER")
    void recorridoYaIniciadoNoOfreceElBotonDeInicio() throws Exception {
        when(logistica.obtenerCamionDeChofer(CHOFER_ID))
                .thenReturn(
                        new CamionDTO(
                                "camion-prueba",
                                "TEST-005",
                                12.0,
                                3.0,
                                800.0,
                                Long.toString(CHOFER_ID),
                                true,
                                true));

        mvc.perform(get("/chofer"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Estado: En traslado")))
                .andExpect(content().string(not(containsString("/chofer/iniciar-ruta"))));
    }
}
