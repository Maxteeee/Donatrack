package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntregasEntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

class DonacionesEntidadServiceTest {
    private final EntidadRestClient donaciones = mock(EntidadRestClient.class);
    private final EntregasEntidadRestClient entregas = mock(EntregasEntidadRestClient.class);
    private final AlmacenFotosEntrega almacen = mock(AlmacenFotosEntrega.class);
    private final DonacionesEntidadService service =
            new DonacionesEntidadService(donaciones, entregas, almacen);
    private final List<MultipartFile> fotos =
            List.of(new MockMultipartFile("fotos", "a.jpg", "image/jpeg", new byte[] {1}));

    @Test
    void combinaCadaDonacionConLaEntregaQueCorrespondeASuEstado() {
        when(donaciones.obtenerDonacionesAsignadas(3L))
                .thenReturn(
                        List.of(
                                donacion(20L, EstadoDonacion.EN_CAMINO),
                                donacion(19L, EstadoDonacion.ENTREGADA),
                                donacion(18L, EstadoDonacion.ASIGNADA)));
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(
                                        1L, "EN_TRASLADO", List.of(20L, 21L), List.of()),
                                new EntregaEntidadDTO(
                                        2L,
                                        "ENTREGADA",
                                        List.of(19L),
                                        List.of("/imagenes/entregas/a.jpg")),
                                new EntregaEntidadDTO(3L, "PENDIENTE", List.of(18L), List.of())));

        var listado = service.listar(3L);

        assertNull(listado.aviso());
        var enCamino = listado.donaciones().get(0);
        assertEquals(1L, enCamino.entregaId());
        assertEquals(2, enCamino.donacionesEnEntrega());
        assertTrue(enCamino.puedeConfirmar());
        assertFalse(enCamino.puedeCargarFotos());
        var recibida = listado.donaciones().get(1);
        assertEquals(2L, recibida.entregaId());
        assertTrue(recibida.puedeCargarFotos());
        assertEquals(List.of("/imagenes/entregas/a.jpg"), recibida.fotos());
        var asignada = listado.donaciones().get(2);
        assertNull(asignada.entregaId());
        assertFalse(asignada.puedeConfirmar());
    }

    @Test
    void agrupaPorEntregaPoneLasEnCaminoPrimeroYLasEntregadasAlFinalSinUnirLasNoAsociadas() {
        when(donaciones.obtenerDonacionesAsignadas(3L))
                .thenReturn(
                        List.of(
                                donacion(20L, EstadoDonacion.EN_CAMINO),
                                donacion(19L, EstadoDonacion.ENTREGADA),
                                donacion(18L, EstadoDonacion.ASIGNADA),
                                donacion(21L, EstadoDonacion.EN_CAMINO),
                                donacion(22L, EstadoDonacion.ENTREGADA),
                                donacion(17L, EstadoDonacion.ASIGNADA),
                                donacion(23L, EstadoDonacion.EN_CAMINO)));
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(
                                        1L, "EN_TRASLADO", List.of(20L, 21L), List.of()),
                                new EntregaEntidadDTO(
                                        2L, "ENTREGADA", List.of(19L, 22L), List.of("foto.jpg")),
                                new EntregaEntidadDTO(3L, "EN_TRASLADO", List.of(23L), List.of())));

        var grupos = service.listar(3L).grupos();

        assertEquals(
                List.of(
                        List.of(20L, 21L),
                        List.of(23L),
                        List.of(18L),
                        List.of(17L),
                        List.of(19L, 22L)),
                grupos.stream()
                        .map(g -> g.donaciones().stream().map(DonacionAsignadaDTO::id).toList())
                        .toList());
        assertEquals(1L, grupos.getFirst().entregaId());
        assertEquals("EN_TRASLADO", grupos.getFirst().estadoEntrega());
        assertEquals(2, grupos.getFirst().donacionesEnEntrega());
        assertTrue(grupos.getFirst().puedeConfirmar());
        assertFalse(grupos.getFirst().puedeCargarFotos());
        assertEquals(List.of("foto.jpg"), grupos.get(4).fotos());
        assertFalse(grupos.get(4).puedeConfirmar());
        assertTrue(grupos.get(4).puedeCargarFotos());
        assertNull(grupos.get(2).entregaId());
        assertNull(grupos.get(3).entregaId());
        assertEquals(3L, grupos.get(1).entregaId());
    }

    @Test
    void agrupaEnLaEntregaCompatibleDeMayorIdAunqueLogisticaRespondaDesordenada() {
        when(donaciones.obtenerDonacionesAsignadas(3L))
                .thenReturn(
                        List.of(
                                donacion(20L, EstadoDonacion.EN_CAMINO),
                                donacion(21L, EstadoDonacion.EN_CAMINO)));
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(
                                        5L, "EN_TRASLADO", List.of(20L, 21L), List.of()),
                                new EntregaEntidadDTO(9L, "ENTREGADA", List.of(20L), List.of()),
                                new EntregaEntidadDTO(1L, "EN_TRASLADO", List.of(20L), List.of())));

        var grupos = service.listar(3L).grupos();

        assertEquals(1, grupos.size());
        assertEquals(5L, grupos.getFirst().entregaId());
        assertEquals(2, grupos.getFirst().donaciones().size());
    }

    @Test
    void sinLogisticaMuestraLasDonacionesSinAccionesYLoAvisa() {
        when(donaciones.obtenerDonacionesAsignadas(3L))
                .thenReturn(
                        List.of(
                                donacion(20L, EstadoDonacion.EN_CAMINO),
                                donacion(21L, EstadoDonacion.EN_CAMINO)));
        when(entregas.obtenerEntregas(3L)).thenThrow(new ResourceAccessException("timeout"));

        var listado = service.listar(3L);

        assertEquals(2, listado.donaciones().size());
        assertEquals(2, listado.grupos().size());
        assertTrue(
                listado.grupos().stream()
                        .allMatch(
                                g ->
                                        g.entregaId() == null
                                                && !g.puedeConfirmar()
                                                && !g.puedeCargarFotos()));
        assertFalse(listado.donaciones().getFirst().puedeConfirmar());
        assertNotNull(listado.aviso());
    }

    @Test
    void sinDonacionesNoConsultaLogistica() {
        when(donaciones.obtenerDonacionesAsignadas(3L)).thenReturn(List.of());
        assertTrue(service.listar(3L).donaciones().isEmpty());
        assertTrue(service.listar(3L).grupos().isEmpty());
        verifyNoInteractions(entregas);
    }

    @Test
    void confirmarGuardaLasFotosConfirmaEnLogisticaYLuegoLasRegistra() {
        entregaEnTraslado();
        when(almacen.guardar(fotos)).thenReturn(List.of("/imagenes/entregas/a.jpg"));

        var resultado = service.confirmarRecepcion(3L, 1L, fotos);

        assertFalse(resultado.fotosPendientes());
        var orden = inOrder(almacen, entregas);
        orden.verify(almacen).validar(fotos);
        orden.verify(entregas).confirmarRecepcion(1L);
        orden.verify(almacen).guardar(fotos);
        orden.verify(entregas).cargarFotos(1L, List.of("/imagenes/entregas/a.jpg"));
        verify(almacen, never()).descartar(any());
    }

    @Test
    void confirmarSinFotosNoLlamaAlRegistroDeFotos() {
        entregaEnTraslado();
        when(almacen.guardar(null)).thenReturn(List.of());

        assertFalse(service.confirmarRecepcion(3L, 1L, null).fotosPendientes());

        verify(entregas).confirmarRecepcion(1L);
        verify(entregas, never()).cargarFotos(any(), any());
    }

    @Test
    void siLogisticaRechazaLaConfirmacionNoSeSubenFotos() {
        entregaEnTraslado();
        when(almacen.guardar(fotos)).thenReturn(List.of("/imagenes/entregas/a.jpg"));
        doThrow(
                        new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY, "No se pudo confirmar la recepción"))
                .when(entregas)
                .confirmarRecepcion(1L);

        assertThrows(
                ResponseStatusException.class, () -> service.confirmarRecepcion(3L, 1L, fotos));

        verify(almacen, never()).guardar(any());
        verify(almacen, never()).descartar(any());
        verify(entregas, never()).cargarFotos(any(), any());
    }

    @Test
    void siFallaElRegistroDeFotosLaConfirmacionQuedaHechaYSeAvisa() {
        entregaEnTraslado();
        when(almacen.guardar(fotos)).thenReturn(List.of("/imagenes/entregas/a.jpg"));
        doThrow(
                        new ResponseStatusException(
                                HttpStatus.BAD_GATEWAY, "No se pudieron guardar las fotos"))
                .when(entregas)
                .cargarFotos(1L, List.of("/imagenes/entregas/a.jpg"));

        assertTrue(service.confirmarRecepcion(3L, 1L, fotos).fotosPendientes());

        verify(entregas).confirmarRecepcion(1L);
        verify(almacen, never()).descartar(any());
    }

    @Test
    void noSePuedeActuarSobreEntregasAjenasNiFueraDeEstado() {
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(1L, "EN_TRASLADO", List.of(20L), List.of()),
                                new EntregaEntidadDTO(2L, "ENTREGADA", List.of(19L), List.of())));

        var ajena =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.confirmarRecepcion(3L, 77L, fotos));
        assertEquals(HttpStatus.NOT_FOUND, ajena.getStatusCode());
        var yaEntregada =
                assertThrows(
                        ResponseStatusException.class,
                        () -> service.reportarNoRecibida(3L, 2L, null));
        assertEquals(HttpStatus.BAD_REQUEST, yaEntregada.getStatusCode());
        var todaviaEnCamino =
                assertThrows(
                        ResponseStatusException.class, () -> service.agregarFotos(3L, 1L, fotos));
        assertEquals(HttpStatus.BAD_REQUEST, todaviaEnCamino.getStatusCode());

        verifyNoInteractions(almacen);
        verify(entregas, never()).confirmarRecepcion(any());
        verify(entregas, never()).reportarNoRecibida(any(), any());
        verify(entregas, never()).cargarFotos(any(), any());
    }

    @Test
    void agregarFotosExigeAlMenosUnaYSoloEnEntregasRecibidas() {
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(new EntregaEntidadDTO(2L, "ENTREGADA", List.of(19L), List.of())));
        when(almacen.guardar(null)).thenReturn(List.of());
        when(almacen.guardar(fotos)).thenReturn(List.of("/imagenes/entregas/b.jpg"));

        assertEquals(
                HttpStatus.BAD_REQUEST,
                assertThrows(
                                ResponseStatusException.class,
                                () -> service.agregarFotos(3L, 2L, null))
                        .getStatusCode());
        service.agregarFotos(3L, 2L, fotos);

        verify(entregas).cargarFotos(2L, List.of("/imagenes/entregas/b.jpg"));
    }

    @Test
    void noRecibidaAvisaALogisticaSoloSiLaEntregaEstaEnCamino() {
        entregaEnTraslado();
        service.reportarNoRecibida(3L, 1L, null);
        verify(entregas).reportarNoRecibida(1L, null);
    }

    @Test
    void minioCaidoNoImpideConfirmarLaRecepcion() {
        entregaEnTraslado();
        when(almacen.guardar(fotos))
                .thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));
        assertTrue(service.confirmarRecepcion(3L, 1L, fotos).fotosPendientes());
        verify(entregas).confirmarRecepcion(1L);
        verify(entregas, never()).cargarFotos(any(), any());
    }

    @Test
    void fotosInvalidasNoConfirmanLaRecepcion() {
        entregaEnTraslado();
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST)).when(almacen).validar(fotos);
        assertThrows(
                ResponseStatusException.class, () -> service.confirmarRecepcion(3L, 1L, fotos));
        verify(entregas, never()).confirmarRecepcion(any());
        verify(almacen, never()).guardar(any());
    }

    @Test
    void rechazoDefinitivoDelRegistroDescartaLasFotos() {
        entregaEnTraslado();
        when(almacen.guardar(fotos)).thenReturn(List.of("/imagenes/entregas/a.jpg"));
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST))
                .when(entregas)
                .cargarFotos(any(), any());
        assertTrue(service.confirmarRecepcion(3L, 1L, fotos).fotosPendientes());
        verify(almacen).descartar(List.of("/imagenes/entregas/a.jpg"));
    }

    private void entregaEnTraslado() {
        when(entregas.obtenerEntregas(3L))
                .thenReturn(
                        List.of(new EntregaEntidadDTO(1L, "EN_TRASLADO", List.of(20L), List.of())));
    }

    private DonacionAsignadaDTO donacion(Long id, EstadoDonacion estado) {
        return new DonacionAsignadaDTO(
                id,
                "Arroz",
                "Campaña",
                "Alimentos",
                estado,
                "Ana Pérez",
                "12,5 kg",
                "30/08/2026",
                "05/09/2026",
                null,
                null,
                0,
                List.of());
    }
}
