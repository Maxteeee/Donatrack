package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@WithMockUser(roles = "ADMINISTRADOR")
class ImportacionesPageTest {
    @Autowired WebApplicationContext context;
    @MockitoBean DonacionesRestClient client;
    @MockitoBean AuthRestClient auth;
    MockMvc mvc;
    UUID id = UUID.randomUUID();

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Admin",
                                "Prueba",
                                "admin@ejemplo.com",
                                RolUsuario.ADMINISTRADOR,
                                null));
    }

    DonacionesRestClient.ImportacionResumen resumen(String estado) {
        return new DonacionesRestClient.ImportacionResumen(
                id,
                "donantes.csv",
                estado,
                Instant.parse("2026-10-27T12:00:00Z"),
                estado.equals("EN_PROCESO") ? null : Instant.parse("2026-10-27T13:00:00Z"),
                !estado.equals("EN_PROCESO"),
                10,
                7,
                1,
                1,
                1,
                null);
    }

    @Test
    void historialCompartidoRenderizaEstadosPaginacionYUnSoloPedidoPorActualizacion()
            throws Exception {
        when(client.listarImportaciones(1))
                .thenReturn(
                        new DonacionesRestClient.HistorialImportaciones(
                                List.of(resumen("EN_PROCESO")), 1, 3, 41));
        mvc.perform(get("/admin/ingresos/importaciones").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("donantes.csv")))
                .andExpect(content().string(containsString("Página 2 de 3")))
                .andExpect(content().string(containsString("27/10/2026 09:00")))
                .andExpect(content().string(containsString("data-activa=\"true\"")));
        verify(client, times(1)).listarImportaciones(1);
        mvc.perform(get("/admin/ingresos/importaciones/fragmento").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<html"))));
        verify(client, times(2)).listarImportaciones(1);
        verifyNoMoreInteractions(client);
    }

    @Test
    void detalleEsAccesiblePorUrlYNoExponeFilasNiCredenciales() throws Exception {
        when(client.obtenerImportacion(id)).thenReturn(resumen("EN_PROCESO"));
        mvc.perform(get("/admin/ingresos/importaciones/" + id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Leyendo archivo")))
                .andExpect(content().string(containsString("Donantes completos")))
                .andExpect(content().string(not(containsString("usuarioAuthId"))))
                .andExpect(content().string(not(containsString("Contraseña inicial"))));
        when(client.obtenerImportacion(id)).thenReturn(resumen("FINALIZADA_CON_ERRORES"));
        mvc.perform(get("/admin/ingresos/importaciones/" + id + "/fragmento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-activa=\"false\"")))
                .andExpect(content().string(not(containsString("Leyendo archivo"))));
    }

    @Test
    void subirRedirigeAlSeguimientoYLosErroresAlHistorial() throws Exception {
        when(client.importarDonantesCsv(any()))
                .thenReturn(new DonacionesRestClient.ResultadoImportacionDonantes(id, "PENDIENTE"));
        var archivo = new MockMultipartFile("archivo", "datos.csv", "text/csv", "csv".getBytes());
        mvc.perform(multipart("/admin/ingresos/donante/importar-csv").file(archivo).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/ingresos/importaciones/" + id));
        mvc.perform(
                        multipart("/admin/ingresos/donante/importar-csv")
                                .file(
                                        new MockMultipartFile(
                                                "archivo",
                                                "datos.txt",
                                                "text/plain",
                                                "csv".getBytes()))
                                .with(csrf()))
                .andExpect(redirectedUrl("/admin/ingresos/importaciones"));
    }

    @Test
    void servicioApagadoMuestraPagina503ConReintentoSinDetallesInternos() throws Exception {
        when(client.listarImportaciones(0))
                .thenThrow(
                        new org.springframework.web.client.ResourceAccessException(
                                "Connection refused http://privado:8080/importaciones"));
        mvc.perform(get("/admin/ingresos/importaciones"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Servicio temporalmente no disponible")))
                .andExpect(content().string(containsString("Reintentar")))
                .andExpect(content().string(containsString("Volver al inicio")))
                .andExpect(content().string(not(containsString("Connection refused"))))
                .andExpect(content().string(not(containsString("privado:8080"))))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    void caidaDurantePollingDevuelve503SinReemplazarLaPantallaPorHtmlDeError() throws Exception {
        when(client.listarImportaciones(0))
                .thenThrow(
                        new org.springframework.web.client.ResourceAccessException(
                                "Servicio apagado"));
        when(client.obtenerImportacion(id))
                .thenThrow(
                        new org.springframework.web.client.ResourceAccessException(
                                "Servicio apagado"));
        mvc.perform(
                        get("/admin/ingresos/importaciones/fragmento")
                                .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(""));
        mvc.perform(
                        get("/admin/ingresos/importaciones/" + id + "/fragmento")
                                .header("X-Requested-With", "XMLHttpRequest"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(""));
    }

    @Test
    void importacionInexistenteMuestra404YUnaCaidaDelDetalleMuestra503() throws Exception {
        when(client.obtenerImportacion(id))
                .thenThrow(
                        org.springframework.web.client.HttpClientErrorException.create(
                                org.springframework.http.HttpStatus.NOT_FOUND,
                                "Not Found",
                                org.springframework.http.HttpHeaders.EMPTY,
                                new byte[0],
                                java.nio.charset.StandardCharsets.UTF_8));
        mvc.perform(get("/admin/ingresos/importaciones/" + id))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("No encontramos esta página")));
        doThrow(new org.springframework.web.client.ResourceAccessException("Servicio apagado"))
                .when(client)
                .obtenerImportacion(id);
        mvc.perform(get("/admin/ingresos/importaciones/" + id))
                .andExpect(status().isServiceUnavailable())
                .andExpect(
                        content().string(containsString("Servicio temporalmente no disponible")));
    }

    @Test
    @org.springframework.security.test.context.support.WithAnonymousUser
    void paginaGeneralDeErrorEsAccesibleSinSesionYNoExponeLaExcepcion() throws Exception {
        mvc.perform(
                        get("/error")
                                .accept(org.springframework.http.MediaType.TEXT_HTML)
                                .requestAttr(
                                        jakarta.servlet.RequestDispatcher.ERROR_STATUS_CODE, 500)
                                .requestAttr(
                                        jakarta.servlet.RequestDispatcher.ERROR_EXCEPTION,
                                        new IllegalStateException("Detalle privado")))
                .andExpect(status().isInternalServerError())
                .andExpect(view().name("error"))
                .andExpect(content().string(containsString("Algo no salió bien")))
                .andExpect(content().string(not(containsString("Detalle privado"))))
                .andExpect(content().string(not(containsString("Reintentar"))))
                .andExpect(content().string(not(containsString("Whitelabel"))));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void unDonanteNoAccedeAlHistorialNiAlDetalle() throws Exception {
        mvc.perform(get("/admin/ingresos/importaciones")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/admin/ingresos/importaciones/" + id))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(client);
    }
}
