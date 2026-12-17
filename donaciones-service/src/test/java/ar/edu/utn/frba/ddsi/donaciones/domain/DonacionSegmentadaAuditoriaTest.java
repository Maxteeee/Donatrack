package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DonacionSegmentadaAuditoriaTest {

    private DonacionSegmentada donacion;
    private final Donante donante = mock(Donante.class);

    @BeforeEach
    void setUp() {

        SubCategoria subCategoria =
                new SubCategoria(
                        "Harina",
                        new Categoria("Alimentos"),
                        TipoBien.SIMPLE,
                        UnidadMedida.KILOGRAMOS);

        Bien bien =
                new Bien("Harina A", null, null, "Descripción", null, 5.0, subCategoria, 1.0, 0.5);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien));

        donacion = new DonacionSegmentada(subCategoria, List.of(bien), donacionOrigen, donante);
    }

    @Test
    void unaTransicionAgregaUnCambioAlHistorial() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        assertEquals(1, donacion.getHistorial().size());
    }

    @Test
    void unaTransicionRegistraEstadoAnteriorYNuevo() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        CambioEstado cambio = donacion.getHistorial().getFirst();

        assertEquals("Deposito", cambio.getEstadoAnterior());
        assertEquals("Asignada", cambio.getEstadoNuevo());
    }

    @Test
    void unaTransicionRegistraElMotivo() {

        String motivo = "Asignación automática";

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, motivo));

        CambioEstado cambio = donacion.getHistorial().getFirst();

        assertEquals(motivo, cambio.getMotivo());
    }

    @Test
    void multiplesTransicionesGeneranMultiplesRegistros() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.INICIAR_TRASLADO, null));

        assertEquals(3, donacion.getHistorial().size());
    }

    @Test
    void elHistorialMantieneElOrdenDeLosCambios() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, "Paso 1"));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, "Paso 2"));

        CambioEstado primerCambio = donacion.getHistorial().get(0);
        CambioEstado segundoCambio = donacion.getHistorial().get(1);

        assertEquals("Deposito", primerCambio.getEstadoAnterior());
        assertEquals("Asignada", primerCambio.getEstadoNuevo());

        assertEquals("Asignada", segundoCambio.getEstadoAnterior());
        assertEquals("ListaParaEntregar", segundoCambio.getEstadoNuevo());
    }

    @Test
    void unaTransicionInvalidaNoGeneraAuditoria() {

        EventoDonacion evento = new EventoDonacion(null, TipoTransicionDonacion.ENTREGAR, null);

        assertThrows(TransicionEstadoInvalidaException.class, () -> donacion.aplicarEvento(evento));

        assertTrue(donacion.getHistorial().isEmpty());
    }
}
