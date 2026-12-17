package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.*;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClientException;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class AdminDestacadasTest {
    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean DonacionesRestClient donaciones;
    @MockitoBean LogisticaRestClient logistica;
    MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Ana",
                                "Pérez",
                                "admin@ejemplo.com",
                                RolUsuario.ADMINISTRADOR,
                                null));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void renderizaSeleccionElegibilidadYDesmarcadoDeAntiguas() throws Exception {
        var hoy = LocalDate.now(ZoneId.of("America/Argentina/Buenos_Aires"));
        when(donaciones.obtenerDonacionesEnDeposito(null, null, null))
                .thenReturn(
                        new PaginaDonacionesDepositoDTO(
                                List.of(
                                        fila(1L, "Entregada", false, hoy),
                                        fila(2L, "Deposito", false, hoy),
                                        fila(3L, "Entregada", true, hoy.minusDays(40)),
                                        fila(4L, "Entregada", false, hoy.minusDays(40))),
                                false,
                                null));
        mvc.perform(get("/admin/deposito"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Destacada")))
                .andExpect(content().string(containsString("/admin/deposito/1/destacada")))
                .andExpect(content().string(containsString("Quitar destacada")))
                .andExpect(content().string(containsString("Solo entregadas")))
                .andExpect(content().string(containsString("Fuera de los últimos 30 días")))
                .andExpect(content().string(containsString("_csrf")));
    }

    private DonacionDepositoDTO fila(Long id, String estado, boolean destacada, LocalDate fecha) {
        return new DonacionDepositoDTO(
                id, "Donante", "Abrigos", 2.0, null, estado, 1L, "Comedor", List.of(), Map.of(),
                destacada, fecha);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void guardaConCsrfYConservaFiltros() throws Exception {
        mvc.perform(
                        post("/admin/deposito/1/destacada")
                                .with(csrf())
                                .param("esDestacada", "true")
                                .param("estado", "Entregada")
                                .param("fechaVencimiento", "23/10/2026"))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        redirectedUrl(
                                "/admin/deposito?estado=Entregada&fechaVencimiento=23%2F10%2F2026"))
                .andExpect(flash().attribute("mensajeExito", "La donación fue destacada."));
        verify(donaciones).actualizarDestacada(1L, true);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void errorNoInformaExito() throws Exception {
        doThrow(new RestClientException("Servicio no disponible"))
                .when(donaciones)
                .actualizarDestacada(1L, false);
        mvc.perform(post("/admin/deposito/1/destacada").with(csrf()).param("esDestacada", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("mensajeError"))
                .andExpect(flash().attributeCount(1));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void sinCsrfNoModifica() throws Exception {
        mvc.perform(post("/admin/deposito/1/destacada").param("esDestacada", "true"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(donaciones);
    }

    @Test
    void anonimoNoModifica() throws Exception {
        mvc.perform(post("/admin/deposito/1/destacada").with(csrf()).param("esDestacada", "true"))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(donaciones);
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void donanteNoModifica() throws Exception {
        mvc.perform(post("/admin/deposito/1/destacada").with(csrf()).param("esDestacada", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/acceso-denegado?ref=ACC-*"));
        verifyNoInteractions(donaciones);
    }
}
