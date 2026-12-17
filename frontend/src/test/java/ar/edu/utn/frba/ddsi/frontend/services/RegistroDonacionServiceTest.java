package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.BienFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonacionFormDTO;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

class RegistroDonacionServiceTest {
    private final AlmacenImagenes imagenes = mock(AlmacenImagenes.class);
    private final DonacionesRestClient donaciones = mock(DonacionesRestClient.class);
    private final RegistroDonacionService servicio =
            new RegistroDonacionService(imagenes, donaciones, new ObjectMapper());
    private final RegistroDonacionFormDTO form = new RegistroDonacionFormDTO();
    private final String referencia = "/imagenes/bienes/12345678-1234-1234-1234-123456789abc.jpg";

    @Test
    void asociaCadaArchivoConSuBienYNoConfiaEnLaUrlDelFormulario() {
        var sinFoto = new BienFormDTO();
        sinFoto.setFoto("https://externo/falso.jpg");
        var conFoto = new BienFormDTO();
        conFoto.setArchivoFoto(new MockMultipartFile("archivoFoto", new byte[] {1}));
        form.setBienes(List.of(sinFoto, conFoto));
        when(imagenes.guardar(eq("bienes"), any(), anyInt())).thenReturn(List.of(referencia));
        doAnswer(
                        invocacion -> {
                            assertNull(sinFoto.getFoto());
                            assertEquals(referencia, conFoto.getFoto());
                            return null;
                        })
                .when(donaciones)
                .crearDonacion(eq(form), any());
        servicio.registrar(form, List.of());
        verify(donaciones).crearDonacion(form, List.of());
        verify(imagenes, never()).descartar(any());
        assertNull(conFoto.getFoto());
    }

    @Test
    void caidaDeMinioImpideCrearDonacionConFotos() {
        when(imagenes.guardar(any(), any(), anyInt()))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        assertThrows(ResponseStatusException.class, () -> servicio.registrar(form, List.of()));
        verifyNoInteractions(donaciones);
    }

    @Test
    void rechazoDefinitivoDescartaPeroTimeoutConservaLasImagenes() {
        when(imagenes.guardar(any(), any(), anyInt())).thenReturn(List.of(referencia));
        doThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST))
                .when(donaciones)
                .crearDonacion(any(), any());
        assertThrows(ResponseStatusException.class, () -> servicio.registrar(form, List.of()));
        verify(imagenes).descartar(List.of(referencia));
        clearInvocations(imagenes);
        doThrow(new ResourceAccessException("timeout"))
                .when(donaciones)
                .crearDonacion(any(), any());
        assertEquals(
                HttpStatus.BAD_GATEWAY,
                assertThrows(
                                ResponseStatusException.class,
                                () -> servicio.registrar(form, List.of()))
                        .getStatusCode());
        verify(imagenes, never()).descartar(any());
    }

    @Test
    void sinFotosPermiteRegistrarSinAccederAMinio() {
        when(imagenes.guardar(any(), any(), anyInt())).thenReturn(List.of());
        servicio.registrar(form, List.of());
        verify(donaciones).crearDonacion(form, List.of());
    }

    @Test
    void conservaCamposDelBackendYDescartaFotosAnteUnRechazoDefinitivo() {
        when(imagenes.guardar(any(), any(), anyInt())).thenReturn(List.of(referencia));
        String cuerpo =
                """
                {"error":"business_rule_violation","message":"Revisá los datos",
                 "timestamp":"2026-11-24T00:00:00Z",
                 "fieldErrors":{"bienes[1].pesoKg":"El peso debe ser mayor a 0"}}
                """;
        doThrow(
                        new HttpClientErrorException(
                                HttpStatus.UNPROCESSABLE_ENTITY,
                                "",
                                cuerpo.getBytes(StandardCharsets.UTF_8),
                                StandardCharsets.UTF_8))
                .when(donaciones)
                .crearDonacion(any(), any());

        var error =
                assertThrows(
                        RegistroDonacionRechazadaException.class,
                        () -> servicio.registrar(form, List.of()));

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatusCode());
        assertEquals("Revisá los datos", error.getReason());
        assertEquals(
                Map.of("bienes[1].pesoKg", "El peso debe ser mayor a 0"), error.getErroresCampos());
        verify(imagenes).descartar(List.of(referencia));
    }

    @Test
    void conservaMensajeSinCamposYUsaAvisoGeneralSiLaRespuestaNoEsJson() {
        when(imagenes.guardar(any(), any(), anyInt())).thenReturn(List.of());
        for (String cuerpo :
                List.of(
                        "{\"message\":\"La subcategoría no está disponible\"}",
                        "<html>Error</html>")) {
            doThrow(
                            new HttpClientErrorException(
                                    HttpStatus.BAD_REQUEST,
                                    "",
                                    cuerpo.getBytes(StandardCharsets.UTF_8),
                                    StandardCharsets.UTF_8))
                    .when(donaciones)
                    .crearDonacion(any(), any());
            var error =
                    assertThrows(
                            RegistroDonacionRechazadaException.class,
                            () -> servicio.registrar(form, List.of()));
            assertTrue(error.getErroresCampos().isEmpty());
            assertEquals(
                    cuerpo.startsWith("{")
                            ? "La subcategoría no está disponible"
                            : "No se pudo registrar la donación. Revisá los datos e intentá nuevamente.",
                    error.getReason());
        }
    }
}
