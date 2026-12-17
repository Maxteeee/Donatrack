package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NotificacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class NotificacionesPageTest {
    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean NotificacionesRestClient client;
    @MockitoBean PerfilActualService perfilActualService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Juan",
                                "Donante",
                                "donante@ejemplo.com",
                                RolUsuario.DONANTE_HUMANO,
                                null));
        // El id de la cuenta (1) no es el id del donante: el perfil se resuelve aparte.
        when(perfilActualService.donanteActualId()).thenReturn(Optional.of(1L));
    }

    @Test
    void renderizaAvisosContadorYTodosLosTiposUsandoElDonanteActual() throws Exception {
        when(client.obtenerNotificacionesPorDonante(1L))
                .thenReturn(
                        List.of(
                                aviso(7L, "EN_CAMINO", false),
                                aviso(6L, "ENTREGA_FALLIDA", false),
                                aviso(5L, "INACTIVIDAD", false),
                                aviso(4L, "ASIGNADA", true),
                                aviso(3L, "MISION_CUMPLIDA", true),
                                aviso(2L, "CAMBIO_CATEGORIA", true),
                                aviso(1L, "RECEPCION_CONFIRMADA", true)));

        String html =
                mvc.perform(get("/donante/notificaciones").param("donanteId", "999"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content().string(containsString("Tenés 3 notificaciones sin leer")))
                        .andExpect(content().string(containsString("Texto del aviso 7")))
                        .andExpect(content().string(containsString("09/10/2026 22:30")))
                        .andExpect(content().string(containsString(">Leída</span>")))
                        .andExpect(content().string(not(containsString("Comedor San José"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertTrue(html.indexOf("Aviso 7") < html.indexOf("Aviso 1"));
        for (String icono :
                List.of(
                        "bi-truck",
                        "bi-exclamation-triangle-fill",
                        "bi-bell-fill",
                        "bi-check-circle-fill",
                        "bi-award-fill",
                        "bi-arrow-up-circle-fill",
                        "bi-box-seam-fill")) {
            assertTrue(html.contains("class=\"bi " + icono + "\""), icono);
        }
        verify(client).obtenerNotificacionesPorDonante(1L);
        verifyNoMoreInteractions(client);
    }

    @Test
    void sinAvisosMuestraEstadoVacioYNoMuestraContador() throws Exception {
        when(client.obtenerNotificacionesPorDonante(1L)).thenReturn(List.of());
        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Todavía no tenés notificaciones.")))
                .andExpect(content().string(not(containsString("dt-notif-banner__title"))))
                .andExpect(content().string(not(containsString("Donación asignada"))));
    }

    @Test
    void falloDeConsultaMuestraErrorYNoFingeUnaBandejaVacia() throws Exception {
        when(client.obtenerNotificacionesPorDonante(1L))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(
                        content().string(containsString("No pudimos cargar tus notificaciones.")))
                .andExpect(
                        content().string(not(containsString("Todavía no tenés notificaciones."))));
    }

    @Test
    void botonEnviaPostDelDonanteActualYLaRecargaReflejaLectura() throws Exception {
        when(client.obtenerNotificacionesPorDonante(1L))
                .thenReturn(
                        List.of(aviso(7L, "EN_CAMINO", false)),
                        List.of(aviso(7L, "EN_CAMINO", true)));

        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "action=\"/donante/notificaciones/leidas\"")))
                .andExpect(content().string(containsString("method=\"post\"")))
                .andExpect(content().string(containsString("type=\"submit\"")))
                .andExpect(content().string(containsString("Tenés 1 notificación sin leer")));

        mvc.perform(post("/donante/notificaciones/leidas").param("donanteId", "999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante/notificaciones"));

        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(">Leída</span>")))
                .andExpect(content().string(containsString("Texto del aviso 7")))
                .andExpect(content().string(not(containsString("dt-notif-banner__title"))))
                .andExpect(content().string(not(containsString("Marcar todas como leídas"))));

        verify(client).marcarTodasComoLeidasPorDonante(1L);
        verify(client, never()).marcarTodasComoLeidasPorDonante(999L);
    }

    @Test
    void falloDeMarcadoNoRedirigeComoSiHubieraFuncionado() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY))
                .when(client)
                .marcarTodasComoLeidasPorDonante(1L);

        mvc.perform(post("/donante/notificaciones/leidas"))
                .andExpect(status().isBadGateway())
                .andExpect(header().doesNotExist("Location"));

        verify(client).marcarTodasComoLeidasPorDonante(1L);
        verifyNoMoreInteractions(client);
    }

    @Test
    void usuarioSinPerfilDeDonanteVeUnAvisoSinConsultarElBackend() throws Exception {
        when(perfilActualService.donanteActualId()).thenReturn(Optional.empty());

        mvc.perform(get("/donante/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Tu usuario no tiene un perfil de donante asociado.")))
                .andExpect(content().string(not(containsString("dt-notif-card"))));

        mvc.perform(post("/donante/notificaciones/leidas"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante/notificaciones"));

        verify(client, never()).obtenerNotificacionesPorDonante(anyLong());
        verify(client, never()).marcarTodasComoLeidasPorDonante(anyLong());
        verifyNoMoreInteractions(client);
    }

    private NotificacionDTO aviso(Long id, String tipo, boolean leida) {
        return new NotificacionDTO(
                id, "Aviso " + id, "Texto del aviso " + id, "09/10/2026 22:30", leida, tipo);
    }
}
