package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.*;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
class AdminDepositoPageTest {
    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean DonacionesRestClient donaciones;
    @MockitoBean LogisticaRestClient logistica;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Ana",
                                "Pérez",
                                "admin@example.com",
                                RolUsuario.ADMINISTRADOR,
                                null));
    }

    private DonacionDepositoDTO fila(long id, String estado) {
        return new DonacionDepositoDTO(
                id,
                "Donante no disponible",
                "Arroz",
                null,
                null,
                estado,
                null,
                null,
                List.of(
                        new CandidatoAsignacionDTO(
                                9007199254740993L, 9007199254740994L, "Comedor")),
                Map.of(),
                false,
                LocalDate.of(2026, 11, 20));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void muestraSiguienteConFiltrosYCantidadDesconocidaSinModificarElFormularioGet()
            throws Exception {
        when(donaciones.obtenerDonacionesEnDeposito(
                        "Deposito", LocalDate.of(2026, 12, 15), "9007199254740992"))
                .thenReturn(
                        new PaginaDonacionesDepositoDTO(
                                List.of(fila(9007199254740993L, "Deposito")),
                                true,
                                "9007199254740993"));
        var html =
                mvc.perform(
                                get("/admin/deposito")
                                        .param("estado", "deposito")
                                        .param("fechaVencimiento", "15/12/2026")
                                        .param("despuesDe", "9007199254740992"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertTrue(html.contains("Cantidad desconocida"));
        assertFalse(html.contains("(x0"));
        assertTrue(html.contains("Sin vencimiento"));
        assertTrue(html.contains("Donante no disponible"));
        assertTrue(html.contains("9007199254740993"));
        assertTrue(html.contains("9007199254740993:9007199254740994"));
        assertTrue(
                html.contains(
                        "estado=Deposito&amp;fechaVencimiento=15/12/2026&amp;despuesDe=9007199254740993"));
        assertTrue(html.contains("rel=\"next\""));
        assertTrue(html.contains("value=\"Deposito\" selected=\"selected\""));
        var forms = Pattern.compile("<form\\b.*?</form>", Pattern.DOTALL).matcher(html);
        int post = 0;
        while (forms.find()) {
            String form = forms.group();
            assertFalse(form.contains("name=\"despuesDe\""));
            if (form.contains("method=\"post\"") && form.contains("/admin/deposito/")) {
                post++;
                assertTrue(form.contains("name=\"_csrf\""));
                assertTrue(form.contains("name=\"estado\" value=\"Deposito\""));
                assertTrue(form.contains("name=\"fechaVencimiento\" value=\"15/12/2026\""));
            }
        }
        assertTrue(post >= 2);
        assertTrue(html.contains("href=\"/admin/deposito\" class=\"btn-outline-primary\">Limpiar"));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void inicioCambioDeFiltroYLimpiezaConsultanSinCursor() throws Exception {
        when(donaciones.obtenerDonacionesEnDeposito(any(), any(), isNull()))
                .thenReturn(new PaginaDonacionesDepositoDTO(List.of(), false, null));
        mvc.perform(get("/admin/deposito"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay donaciones que coincidan")))
                .andExpect(content().string(not(containsString("rel=\"next\""))));
        mvc.perform(get("/admin/deposito").param("estado", "Vencida")).andExpect(status().isOk());
        mvc.perform(get("/admin/deposito").param("estado", "").param("fechaVencimiento", ""))
                .andExpect(status().isOk());
        verify(donaciones, times(2)).obtenerDonacionesEnDeposito(null, null, null);
        verify(donaciones).obtenerDonacionesEnDeposito("Vencida", null, null);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void falloDeLecturaNoMuestraAusenciaDeCoincidenciasNiDetallesInternos() throws Exception {
        when(donaciones.obtenerDonacionesEnDeposito(null, null, null))
                .thenThrow(new LecturaDepositoException());
        mvc.perform(get("/admin/deposito"))
                .andExpect(status().isBadGateway())
                .andExpect(view().name("admin/gestion-deposito"))
                .andExpect(content().string(containsString("No se pudo cargar el listado")))
                .andExpect(content().string(not(containsString("No hay donaciones que coincidan"))))
                .andExpect(content().string(not(containsString("rel=\"next\""))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vencida", "restaurar", "asignacion", "destacada"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void accionesConservanFiltrosYFlashYDescartanCursor(String accion) throws Exception {
        mvc.perform(
                        post("/admin/deposito/9007199254740993/" + accion)
                                .with(csrf())
                                .param("estado", "Deposito")
                                .param("fechaVencimiento", "15/12/2026")
                                .param("despuesDe", "999")
                                .param("destino", "8:18")
                                .param("esDestacada", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        redirectedUrl(
                                "/admin/deposito?estado=Deposito&fechaVencimiento=15%2F12%2F2026"))
                .andExpect(flash().attributeExists("mensajeExito"));
        switch (accion) {
            case "vencida" -> verify(donaciones).marcarComoVencida(9007199254740993L);
            case "restaurar" -> verify(donaciones).restaurarDonacion(9007199254740993L);
            case "asignacion" ->
                    verify(donaciones)
                            .asignarDonacion(
                                    eq(9007199254740993L),
                                    argThat(f -> f.entidadId() == 8 && f.necesidadId() == 18));
            default -> verify(donaciones).actualizarDestacada(9007199254740993L, true);
        }
        verifyNoMoreInteractions(donaciones);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void asignacionInvalidaConservaFiltrosYMensajeSinEscribir() throws Exception {
        mvc.perform(
                        post("/admin/deposito/1/asignacion")
                                .with(csrf())
                                .param("estado", "Asignada")
                                .param("fechaVencimiento", "15/12/2026")
                                .param("despuesDe", "20"))
                .andExpect(
                        redirectedUrl(
                                "/admin/deposito?estado=Asignada&fechaVencimiento=15%2F12%2F2026"))
                .andExpect(
                        flash().attribute(
                                        "mensajeError",
                                        "Elegí una entidad para asignar la donación."));
        verifyNoInteractions(donaciones);
    }

    @ParameterizedTest
    @ValueSource(strings = {"vencida", "restaurar", "asignacion", "destacada"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void todasLasAccionesExigenCsrf(String accion) throws Exception {
        mvc.perform(
                        post("/admin/deposito/1/" + accion)
                                .param("destino", "8:18")
                                .param("esDestacada", "true"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(donaciones);
    }

    @Test
    void anonimoNoLeeElListado() throws Exception {
        mvc.perform(get("/admin/deposito"))
                .andExpect(redirectedUrlPattern("/login?motivo=SESION_REQUERIDA*"));
        verifyNoInteractions(donaciones);
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void otroRolNoLeeNiModifica() throws Exception {
        mvc.perform(get("/admin/deposito"))
                .andExpect(redirectedUrlPattern("/acceso-denegado?ref=ACC-*"));
        for (String accion : List.of("vencida", "restaurar", "asignacion", "destacada"))
            mvc.perform(
                            post("/admin/deposito/1/" + accion)
                                    .with(csrf())
                                    .param("destino", "8:18")
                                    .param("esDestacada", "true"))
                    .andExpect(redirectedUrlPattern("/acceso-denegado?ref=ACC-*"));
        verifyNoInteractions(donaciones);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "", "abc", "9223372036854775808"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void cursorInvalidoEs400AntesDelCliente(String cursor) throws Exception {
        mvc.perform(get("/admin/deposito").param("despuesDe", cursor))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(donaciones);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void estadoDesconocidoYFechaIrrealNoConsultanBackend() throws Exception {
        mvc.perform(get("/admin/deposito").param("estado", "otro&x=1"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/admin/deposito").param("fechaVencimiento", "31/02/2026"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(donaciones);
    }
}
