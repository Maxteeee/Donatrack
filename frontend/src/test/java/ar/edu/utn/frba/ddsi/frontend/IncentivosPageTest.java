package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.IncentivosResumenDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.InsigniaProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MisionProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class IncentivosPageTest {

    @Autowired private WebApplicationContext context;
    @MockitoBean private AuthRestClient auth;
    @MockitoBean private IncentivosRestClient incentivosClient;
    @MockitoBean private PerfilActualService perfilActualService;

    @BeforeEach
    void autenticar() {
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
    void muestraMisionesYResumenSinPuntos() throws Exception {
        when(incentivosClient.obtenerProgresoIncentivos(1L))
                .thenReturn(new IncentivosResumenDTO(0, 0, List.of(), List.of()));

        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Insignias ganadas")))
                .andExpect(content().string(containsString("</i> Misiones</h2>")))
                .andExpect(content().string(containsString("No tenés misiones por el momento.")))
                .andExpect(content().string(not(containsString("puntos"))));
    }

    @Test
    void muestraActualCompletadasYFuturasConTodasLasInsignias() throws Exception {
        var misiones =
                List.of(
                        new MisionProgresoDTO(
                                2L,
                                "Actual visible",
                                "Cinco entregas",
                                "Solidario",
                                2,
                                5,
                                EstadoMision.EN_CURSO,
                                false),
                        new MisionProgresoDTO(
                                1L,
                                "Completada visible",
                                "Primer logro",
                                "Iniciador",
                                1,
                                1,
                                EstadoMision.COMPLETADA,
                                false),
                        new MisionProgresoDTO(
                                3L,
                                "Futura visible",
                                "Próximo logro",
                                "Constante",
                                0,
                                3,
                                EstadoMision.PENDIENTE,
                                true));
        var insignias =
                List.of(
                        new InsigniaProgresoDTO(
                                1L, "uno.svg", "Insignia ganada", true, LocalDate.of(2026, 10, 10)),
                        new InsigniaProgresoDTO(2L, "dos.svg", "Insignia bloqueada", false, null),
                        new InsigniaProgresoDTO(3L, "tres.svg", "Insignia sin fecha", true, null));
        when(incentivosClient.obtenerProgresoIncentivos(1L))
                .thenReturn(new IncentivosResumenDTO(2, 3, misiones, insignias));

        String html =
                MockMvcBuilders.webAppContextSetup(context)
                        .build()
                        .perform(get("/donante/incentivos"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("2 de 3")))
                        .andExpect(content().string(containsString("2/5")))
                        .andExpect(content().string(containsString("Próximamente")))
                        .andExpect(content().string(containsString("Ganada el 10/10/2026")))
                        .andExpect(content().string(containsString("Insignia bloqueada")))
                        .andExpect(content().string(containsString("Insignia sin fecha")))
                        .andExpect(content().string(not(containsString("Ganada el null"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        org.junit.jupiter.api.Assertions.assertTrue(
                html.indexOf("Actual visible") < html.indexOf("Completada visible"));
        org.junit.jupiter.api.Assertions.assertTrue(
                html.indexOf("Completada visible") < html.indexOf("Futura visible"));
    }

    @Test
    void sinPerfilDeIncentivosMuestraLaPaginaVaciaEnLugarDeUn404() throws Exception {
        when(incentivosClient.obtenerProgresoIncentivos(1L))
                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Perfil de incentivos no encontrado"));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Tu perfil de incentivos todavía no está disponible.")))
                .andExpect(content().string(containsString("No tenés misiones por el momento.")));
    }

    @Test
    void noOcultaErroresDelClienteConDatosSimulados() throws Exception {
        when(incentivosClient.obtenerProgresoIncentivos(1L))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));
        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/donante/incentivos"))
                .andExpect(status().isBadGateway());
    }

    @Test
    void usuarioSinPerfilDeDonanteVeLaPaginaVaciaSinConsultarIncentivos() throws Exception {
        when(perfilActualService.donanteActualId()).thenReturn(Optional.empty());

        MockMvcBuilders.webAppContextSetup(context)
                .build()
                .perform(get("/donante/incentivos"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Tu perfil de incentivos todavía no está disponible.")))
                .andExpect(content().string(containsString("No tenés misiones por el momento.")));

        verify(incentivosClient, never()).obtenerProgresoIncentivos(anyLong());
    }
}
