package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import io.minio.*;
import io.minio.errors.ErrorResponseException;
import io.minio.messages.ErrorResponse;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

class AlmacenFotosEntregaTest {
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] WEBP = {'R', 'I', 'F', 'F', 0, 0, 0, 0, 'W', 'E', 'B', 'P'};
    private final MinioClient cliente = mock(MinioClient.class);
    private final AlmacenImagenes imagenes = new AlmacenImagenes(cliente, "pruebas");
    private final AlmacenFotosEntrega almacen = new AlmacenFotosEntrega(imagenes);

    @Test
    void guardaConNombreAleatorioTipoRealYBucketPrivado() throws Exception {
        var urls = almacen.guardar(List.of(foto(JPG), foto(PNG), foto(WEBP)));
        assertTrue(urls.getFirst().matches("/imagenes/entregas/[0-9a-f-]{36}\\.jpg"));
        assertTrue(urls.get(1).endsWith(".png"));
        assertTrue(urls.get(2).endsWith(".webp"));
        var argumentos = ArgumentCaptor.forClass(PutObjectArgs.class);
        verify(cliente, times(3)).putObject(argumentos.capture());
        assertEquals("image/jpeg", argumentos.getAllValues().get(0).contentType().toString());
        assertEquals("image/png", argumentos.getAllValues().get(1).contentType().toString());
        assertEquals("image/webp", argumentos.getAllValues().get(2).contentType().toString());
        assertEquals("pruebas", argumentos.getValue().bucket());
        verify(cliente).makeBucket(any());
    }

    @Test
    void validaTodoAntesDeEscribirAunqueLaExtensionOMimeMientan() {
        var falsa = new MockMultipartFile("fotos", "foto.jpg", "image/jpeg", "<script>".getBytes());
        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                                ResponseStatusException.class,
                                () -> almacen.guardar(List.of(foto(JPG), falsa)))
                        .getStatusCode());
        verifyNoInteractions(cliente);
    }

    @Test
    void limitaCantidadYTamanioEIgnoraVacias() {
        assertThrows(
                ResponseStatusException.class,
                () -> almacen.guardar(Collections.nCopies(6, foto(JPG))));
        MultipartFile grande = mock(MultipartFile.class);
        when(grande.getSize()).thenReturn(AlmacenImagenes.MAXIMO_POR_FOTO + 1);
        assertThrows(ResponseStatusException.class, () -> almacen.guardar(List.of(grande)));
        assertTrue(almacen.guardar(null).isEmpty());
        assertTrue(almacen.guardar(List.of(new MockMultipartFile("fotos", new byte[0]))).isEmpty());
        verifyNoInteractions(cliente);
    }

    @Test
    void limpiaTodasLasEscriturasIntentadasSiFallaUnaSubidaParcial() throws Exception {
        when(cliente.bucketExists(any())).thenReturn(true);
        when(cliente.putObject(any()))
                .thenReturn(null)
                .thenThrow(new IllegalStateException("timeout"));
        assertEquals(
                HttpStatus.SERVICE_UNAVAILABLE,
                assertThrows(
                                ResponseStatusException.class,
                                () -> almacen.guardar(List.of(foto(JPG), foto(PNG))))
                        .getStatusCode());
        verify(cliente, times(2)).removeObject(any());
        verify(cliente, never()).makeBucket(any());
    }

    @Test
    void descartarSoloAceptaReferenciasPropiasYNoOcultaElErrorOriginal() throws Exception {
        doThrow(new IllegalStateException("sin servicio")).when(cliente).removeObject(any());
        assertDoesNotThrow(
                () ->
                        almacen.descartar(
                                List.of(
                                        "/imagenes/entregas/12345678-1234-1234-1234-123456789abc.jpg",
                                        "/imagenes/entregas/../otra.jpg",
                                        "/imagenes/otros/a.jpg",
                                        "https://otro/foto.jpg")));
        verify(cliente).removeObject(any());
    }

    @Test
    void rechazaRutasArbitrariasYTraduceObjetosFaltantes() throws Exception {
        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(
                                ResponseStatusException.class,
                                () -> imagenes.abrir("entregas", "../secreto.jpg"))
                        .getStatusCode());
        assertThrows(ResponseStatusException.class, () -> imagenes.abrir("otros", "a.jpg"));
        verifyNoInteractions(cliente);
        when(cliente.getObject(any()))
                .thenThrow(
                        new ErrorResponseException(
                                new ErrorResponse("NoSuchKey", "", "", "", "", "", ""), null, ""));
        assertEquals(
                HttpStatus.NOT_FOUND,
                assertThrows(
                                ResponseStatusException.class,
                                () ->
                                        imagenes.abrir(
                                                "bienes",
                                                "12345678-1234-1234-1234-123456789abc.jpg"))
                        .getStatusCode());
    }

    @Test
    void crearBucketToleraOtraSolicitudConcurrente() throws Exception {
        doThrow(
                        new ErrorResponseException(
                                new ErrorResponse(
                                        "BucketAlreadyOwnedByYou", "", "", "", "", "", ""),
                                null,
                                ""))
                .when(cliente)
                .makeBucket(any());
        assertEquals(1, almacen.guardar(List.of(foto(JPG))).size());
    }

    private MockMultipartFile foto(byte[] contenido) {
        return new MockMultipartFile(
                "fotos", "../../etc/passwd.exe", "application/octet-stream", contenido);
    }
}
