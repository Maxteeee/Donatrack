package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.batch.TransicionEstadoInvalidaException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DonacionSegmentadaEstadosTest {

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
    void repetirPlanificacionNoDuplicaElHistorial() {
        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));
        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null));
        int cambios = donacion.getHistorial().size();

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null));

        assertInstanceOf(ListaParaEntregar.class, donacion.getEstadoActual());
        assertEquals(cambios, donacion.getHistorial().size());
    }

    @Test
    void unaDonacionNuevaEmpiezaEnDeposito() {

        assertInstanceOf(Deposito.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionEnDepositoPuedeAsignarse() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        assertInstanceOf(Asignada.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionEnDepositoPuedeVencerse() {

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.VENCER, "Producto vencido"));

        assertInstanceOf(Vencida.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionAsignadaPuedePasarAListaParaEntregar() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null));

        assertInstanceOf(ListaParaEntregar.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionListaParaEntregarPuedePasarAEnTraslado() {

        pasarAEnTraslado();

        assertInstanceOf(EnTraslado.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionEnTrasladoPuedeEntregarse() {

        pasarAEnTraslado();

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ENTREGAR, null));

        assertInstanceOf(Entregada.class, donacion.getEstadoActual());
    }

    @Test
    void unaDonacionEnTrasladoPuedeFallarEntrega() {

        pasarAEnTraslado();

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.FALLAR_ENTREGA, "No habia nadie"));

        assertInstanceOf(EntregaFallida.class, donacion.getEstadoActual());
    }

    @Test
    void unaEntregaFallidaPuedeVolverADeposito() {

        pasarAEntregaFallida();

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.VOLVER_A_DEPOSITO, "Reingreso"));

        assertInstanceOf(Deposito.class, donacion.getEstadoActual());
    }

    @Test
    void noSePuedeEntregarDesdeDeposito() {

        EventoDonacion evento = new EventoDonacion(null, TipoTransicionDonacion.ENTREGAR, null);

        assertThrows(TransicionEstadoInvalidaException.class, () -> donacion.aplicarEvento(evento));
    }

    @Test
    void noSePuedePlanificarEntregaDesdeDeposito() {

        EventoDonacion evento =
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null);

        assertThrows(TransicionEstadoInvalidaException.class, () -> donacion.aplicarEvento(evento));
    }

    @Test
    void unaDonacionEntregadaNoPuedeCambiarMasDeEstado() {

        pasarAEntregada();

        EventoDonacion evento =
                new EventoDonacion(null, TipoTransicionDonacion.VOLVER_A_DEPOSITO, null);

        assertThrows(TransicionEstadoInvalidaException.class, () -> donacion.aplicarEvento(evento));
    }

    @Test
    void unaDonacionVencidaNoPuedeCambiarMasDeEstado() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.VENCER, "Vencida"));

        EventoDonacion evento = new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null);

        assertThrows(TransicionEstadoInvalidaException.class, () -> donacion.aplicarEvento(evento));
    }

    private void pasarAEnTraslado() {

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ASIGNAR, null));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.PLANIFICAR_ENTREGA, null));

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.INICIAR_TRASLADO, null));
    }

    private void pasarAEntregaFallida() {

        pasarAEnTraslado();

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.FALLAR_ENTREGA, "No habia nadie"));
    }

    private void pasarAEntregada() {

        pasarAEnTraslado();

        donacion.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.ENTREGAR, null));
    }
}
