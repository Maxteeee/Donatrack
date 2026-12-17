package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonacionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.services.AlmacenImagenes;
import ar.edu.utn.frba.ddsi.frontend.services.RegistroDonacionRechazadaException;
import ar.edu.utn.frba.ddsi.frontend.services.RegistroDonacionService;
import io.minio.GetObjectResponse;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import okhttp3.Headers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
class ImagenesPageTest {
    private static final String NOMBRE = "12345678-1234-1234-1234-123456789abc.jpg";
    @Autowired private WebApplicationContext context;
    @MockitoBean private AlmacenImagenes imagenes;
    @MockitoBean private RegistroDonacionService registro;
    @MockitoBean private DonacionesRestClient donaciones;
    @MockitoBean private AuthRestClient auth;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(donaciones.obtenerSubcategorias()).thenReturn(List.of());
    }

    @Test
    void entregaPublicaTransmiteContenidoYCierraElStream() throws Exception {
        var contenido =
                spy(
                        new GetObjectResponse(
                                new Headers.Builder().build(),
                                "bucket",
                                "",
                                NOMBRE,
                                new ByteArrayInputStream(new byte[] {1, 2, 3})));
        when(imagenes.abrir("entregas", NOMBRE)).thenReturn(contenido);
        mvc.perform(get("/imagenes/entregas/" + NOMBRE))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(new byte[] {1, 2, 3}));
        verify(contenido).close();
    }

    @Test
    void bienSinSesionNoLeeMinio() throws Exception {
        mvc.perform(get("/imagenes/bienes/" + NOMBRE)).andExpect(status().is3xxRedirection());
        verifyNoInteractions(imagenes);
    }

    @Test
    @WithMockUser
    void bienConSesionPuedeLeerseYNoSeCacheaPublicamente() throws Exception {
        when(imagenes.abrir("bienes", NOMBRE))
                .thenReturn(
                        new GetObjectResponse(
                                new Headers.Builder().build(),
                                "bucket",
                                "",
                                NOMBRE,
                                new ByteArrayInputStream(new byte[0])));
        mvc.perform(get("/imagenes/bienes/" + NOMBRE))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "private, no-store"));
    }

    @Test
    void objetoFaltanteResponde404() throws Exception {
        when(imagenes.abrir("entregas", NOMBRE))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND));
        mvc.perform(get("/imagenes/entregas/" + NOMBRE)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void multipartAsociaLasFotosALosIndicesCorrectos() throws Exception {
        var foto =
                new MockMultipartFile(
                        "bienes[1].archivoFoto", "foto.jpg", "image/jpeg", new byte[] {1});
        mvc.perform(
                        formulario()
                                .file(foto)
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/ingresos/donacion"));
        var captor = ArgumentCaptor.forClass(RegistroDonacionFormDTO.class);
        verify(registro).registrar(captor.capture(), any());
        assertNull(captor.getValue().getBienes().getFirst().getArchivoFoto());
        assertArrayEquals(
                new byte[] {1}, captor.getValue().getBienes().get(1).getArchivoFoto().getBytes());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void errorPorFotoConservaCamposYAvisaQueHayQueSeleccionarlaDeNuevo() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Foto inválida"))
                .when(imagenes)
                .validar(any(org.springframework.web.multipart.MultipartFile.class));
        mvc.perform(
                        formulario()
                                .file(
                                        new MockMultipartFile(
                                                "bienes[1].archivoFoto", new byte[] {1}))
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(
                        model().attributeHasFieldErrors("nuevaDonacion", "bienes[1].archivoFoto"))
                .andExpect(content().string(containsString("data-con-errores=\"true\"")))
                .andExpect(
                        result ->
                                assertTrue(
                                        java.util.regex.Pattern.compile(
                                                        "<button[^>]*\\bis-invalid\\b[^>]*>")
                                                .matcher(result.getResponse().getContentAsString())
                                                .find()))
                .andExpect(content().string(containsString("Volvé a seleccionar")))
                .andExpect(content().string(containsString("Bien segundo")))
                .andExpect(content().string(containsString("multipart/form-data")));
        verifyNoInteractions(registro);
    }

    private MockMultipartHttpServletRequestBuilder formulario() {
        var pedido = multipart("/admin/ingresos/donacion");
        pedido.param("donanteId", "1").param("descripcion", "Campaña");
        for (int i = 0; i < 2; i++) {
            String base = "bienes[" + i + "].";
            pedido.param(base + "nombre", i == 0 ? "Bien primero" : "Bien segundo")
                    .param(base + "descripcion", "Descripción")
                    .param(base + "cantidad", "1")
                    .param(base + "subCategoriaId", "2")
                    .param(base + "pesoKg", "1")
                    .param(base + "volumenM3", "1");
        }
        return pedido;
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void rechazosDelBackendSeMuestranEnElBienCorrectoYConservanLosDatos() throws Exception {
        doThrow(
                        new RegistroDonacionRechazadaException(
                                HttpStatus.UNPROCESSABLE_ENTITY,
                                "Revisá los datos",
                                Map.of(
                                        "bienes[1].pesoKg", "El peso del segundo bien es inválido",
                                        "bienes[1].fechaVencimiento",
                                                "La fecha de vencimiento no puede ser anterior a hoy"),
                                null))
                .when(registro)
                .registrar(any(), any());
        mvc.perform(
                        formulario()
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(
                        model().attributeHasFieldErrors(
                                        "nuevaDonacion",
                                        "bienes[1].pesoKg",
                                        "bienes[1].fechaVencimiento"))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Bien 2: El peso del segundo bien es inválido")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Bien 2: La fecha de vencimiento no puede ser anterior a hoy")))
                .andExpect(content().string(containsString("value=\"Bien segundo\"")));
    }

    @ParameterizedTest
    @CsvSource({
        "cantidad,abc,Ingresá una cantidad válida",
        "pesoKg,abc,Ingresá un peso válido en kilogramos",
        "volumenM3,abc,Ingresá un volumen válido en metros cúbicos"
    })
    @WithMockUser(roles = "ADMINISTRADOR")
    void formatosInvalidosTienenMensajesClarosSinEnviarElAlta(
            String campo, String valor, String mensaje) throws Exception {
        var pedido = formulario();
        // Reemplaza el valor válido del formulario de base.
        mvc.perform(
                        pedido.with(
                                        request -> {
                                            request.setParameter("bienes[1]." + campo, valor);
                                            return request;
                                        })
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("nuevaDonacion", "bienes[1]." + campo))
                .andExpect(content().string(containsString(mensaje)));
        verifyNoInteractions(registro);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"02/20/2030", "31/02/2030", "29/02/2030", "2/20/2030", "31/2/2030", "fecha"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void fechaInexistenteExplicaElErrorYConservaLoIngresado(String fecha) throws Exception {
        mvc.perform(
                        formulario()
                                .with(
                                        request -> {
                                            request.setParameter(
                                                    "bienes[1].fechaVencimiento", fecha);
                                            return request;
                                        })
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(
                        model().attributeHasFieldErrors(
                                        "nuevaDonacion", "bienes[1].fechaVencimiento"))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Ingresá una fecha que exista en el calendario, en formato día/mes/año. Ejemplo: 05/12/2030")))
                .andExpect(content().string(containsString("value=\"" + fecha + "\"")));
        verifyNoInteractions(registro);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void camposRemotosDesconocidosSeMuestranComoAvisoSinAccederAPropiedadesAjenas()
            throws Exception {
        doThrow(
                        new RegistroDonacionRechazadaException(
                                HttpStatus.BAD_REQUEST,
                                "Revisá los datos",
                                Map.of("bienes[99999].nombre", "El backend rechazó el bien"),
                                null))
                .when(registro)
                .registrar(any(), any());
        mvc.perform(
                        formulario()
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("El backend rechazó el bien")));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void errorDelDonanteMarcaElBuscadorVisibleParaRecibirElFoco() throws Exception {
        doThrow(
                        new RegistroDonacionRechazadaException(
                                HttpStatus.NOT_FOUND,
                                "Elegí otro donante",
                                Map.of("donanteId", "Elegí otro donante"),
                                null))
                .when(registro)
                .registrar(any(), any());
        mvc.perform(
                        formulario()
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(
                        result -> {
                            var input =
                                    java.util.regex.Pattern.compile(
                                                    "<input\\b[^>]*id=\"donante-buscar\"[^>]*>")
                                            .matcher(result.getResponse().getContentAsString());
                            assertTrue(input.find());
                            assertTrue(input.group().contains("is-invalid"));
                            assertTrue(input.group().contains("aria-invalid=\"true\""));
                        });
    }

    @ParameterizedTest
    @ValueSource(strings = {"5/2/2040", "05/2/2040", "5/02/2040", "05/02/2040"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void aceptaDiaYMesDeUnDigitoAunqueElClienteNoNormalice(String fecha) throws Exception {
        mvc.perform(
                        formulario()
                                .with(
                                        request -> {
                                            request.setParameter(
                                                    "bienes[1].fechaVencimiento", fecha);
                                            return request;
                                        })
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().is3xxRedirection());
        var formulario = ArgumentCaptor.forClass(RegistroDonacionFormDTO.class);
        verify(registro).registrar(formulario.capture(), any());
        assertEquals(
                java.time.LocalDate.of(2040, 2, 5),
                formulario.getValue().getBienes().get(1).getFechaVencimiento());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void alVolverConOtroErrorPresentaLaFechaConDosDigitos() throws Exception {
        mvc.perform(
                        formulario()
                                .with(
                                        request -> {
                                            request.setParameter(
                                                    "bienes[1].fechaVencimiento", "5/2/2040");
                                            request.setParameter("bienes[1].pesoKg", "0");
                                            return request;
                                        })
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"05/02/2040\"")))
                .andExpect(content().string(containsString("data-fecha-libre")))
                .andExpect(model().attributeHasFieldErrors("nuevaDonacion", "bienes[1].pesoKg"));
        verifyNoInteractions(registro);
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void formularioExponeLosObligatoriosYConservaLosNumerosParaValidarlosEnElServidor()
            throws Exception {
        when(donaciones.obtenerSubcategorias())
                .thenReturn(
                        List.of(
                                new SubcategoriaDTO(
                                        2L, "Leche", 1L, "Alimentos", "PERECEDERO", "LITROS"),
                                new SubcategoriaDTO(
                                        3L, "Cuadernos", 2L, "Útiles", "SIMPLE", "UNIDADES")));
        var resultado =
                mvc.perform(get("/admin/ingresos/donacion"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "data-obligatorio=\"La cantidad es obligatoria\"")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "data-obligatorio=\"El nombre del bien es obligatorio\"")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "data-obligatorio=\"Indicá la fecha de vencimiento del bien\"")))
                        .andExpect(content().string(containsString("data-numero-libre")))
                        .andReturn();
        // Artefacto para comprobar la interacción JS con el HTML real de Thymeleaf en un navegador.
        var destino = java.nio.file.Path.of("target", "bienes-obligatorios", "formulario.html");
        java.nio.file.Files.createDirectories(destino.getParent());
        java.nio.file.Files.writeString(destino, resultado.getResponse().getContentAsString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-5", "0"})
    @WithMockUser(roles = "ADMINISTRADOR")
    void elServidorSigueRechazandoCantidadesNoPositivas(String cantidad) throws Exception {
        mvc.perform(
                        formulario()
                                .with(
                                        request -> {
                                            request.setParameter("bienes[0].cantidad", cantidad);
                                            return request;
                                        })
                                .with(
                                        org.springframework.security.test.web.servlet.request
                                                .SecurityMockMvcRequestPostProcessors.csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("nuevaDonacion", "bienes[0].cantidad"))
                .andExpect(content().string(containsString("La cantidad debe ser mayor a 0")));
        verifyNoInteractions(registro);
    }
}
