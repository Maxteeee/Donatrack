package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class NecesidadTest {

    private Categoria categoria;
    private SubCategoria subArroz;
    private SubCategoria subFideos;
    private final Donante donante = mock(Donante.class);

    @BeforeEach
    void setUp() {

        categoria = new Categoria("Alimentos");

        subArroz = new SubCategoria("Arroz", categoria, TipoBien.SIMPLE, UnidadMedida.KILOGRAMOS);

        subFideos = new SubCategoria("Fideos", categoria, TipoBien.SIMPLE, UnidadMedida.KILOGRAMOS);
    }

    @Test
    void deberiaAcumularDonacionesYEstarSatisfecha() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Necesitamos arroz",
                        subArroz,
                        10,
                        LocalDate.now());

        Bien bien1 = crearBien("Arroz 1", 4.0, subArroz);
        Bien bien2 = crearBien("Arroz 2", 6.0, subArroz);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien1, bien2));

        DonacionSegmentada d1 =
                new DonacionSegmentada(subArroz, List.of(bien1), donacionOrigen, donante);

        DonacionSegmentada d2 =
                new DonacionSegmentada(subArroz, List.of(bien2), donacionOrigen, donante);

        d1.setEstadoActual(new Entregada());
        necesidad.recibir(d1);
        d2.setEstadoActual(new Entregada());
        necesidad.recibir(d2);

        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void noDeberiaEstarSatisfechaSiLaCantidadEsInsuficiente() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Necesitamos arroz",
                        subArroz,
                        10,
                        LocalDate.now());

        Bien bien = crearBien("Arroz", 4.0, subArroz);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien));

        DonacionSegmentada donacion =
                new DonacionSegmentada(subArroz, List.of(bien), donacionOrigen, donante);

        donacion.setEstadoActual(new Entregada());
        necesidad.recibir(donacion);

        assertFalse(necesidad.estaSatisfecha());
    }

    @Test
    void deberiaLanzarExcepcionSiLaSubcategoriaNoCoincide() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Necesitamos arroz",
                        subArroz,
                        10,
                        LocalDate.now());

        Bien bien = crearBien("Fideos", 5.0, subFideos);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien));

        DonacionSegmentada donacion =
                new DonacionSegmentada(subFideos, List.of(bien), donacionOrigen, donante);

        assertThrows(BusinessRuleException.class, () -> necesidad.recibir(donacion));
    }

    @Test
    void donacionesSeAgreganALaEtapaActual() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.RECURRENTE,
                        new Periodo(TipoPeriodo.SEMANA, 1),
                        "Necesitamos arroz semanal",
                        subArroz,
                        10,
                        LocalDate.of(2024, 1, 1));

        Bien bien1 = crearBien("Arroz 1", 5.0, subArroz);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien1));

        DonacionSegmentada donacion1 =
                new DonacionSegmentada(subArroz, List.of(bien1), donacionOrigen, donante);

        donacion1.setEstadoActual(new Entregada());
        necesidad.recibir(donacion1);

        necesidad.crearNuevaEtapa();

        Bien bien2 = crearBien("Arroz 2", 5.0, subArroz);

        DonacionSegmentada donacion2 =
                new DonacionSegmentada(subArroz, List.of(bien2), donacionOrigen, donante);

        donacion2.setEstadoActual(new Entregada());
        necesidad.recibir(donacion2);

        assertEquals(2, necesidad.getEtapas().size());

        EtapaNecesidad etapa1 = necesidad.getEtapas().get(0);
        EtapaNecesidad etapa2 = necesidad.getEtapas().get(1);

        assertEquals(5, etapa1.getCantidadRecibida());
        assertEquals(5, etapa2.getCantidadRecibida());
    }

    @Test
    void multiplesDonacionesAcumuladasSumanCorrectamente() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Necesitamos arroz",
                        subArroz,
                        20,
                        LocalDate.now());

        Bien bien1 = crearBien("Arroz 1", 5.0, subArroz);
        Bien bien2 = crearBien("Arroz 2", 7.0, subArroz);
        Bien bien3 = crearBien("Arroz 3", 8.0, subArroz);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(bien1, bien2, bien3));

        DonacionSegmentada d1 =
                new DonacionSegmentada(subArroz, List.of(bien1), donacionOrigen, donante);

        DonacionSegmentada d2 =
                new DonacionSegmentada(subArroz, List.of(bien2), donacionOrigen, donante);

        DonacionSegmentada d3 =
                new DonacionSegmentada(subArroz, List.of(bien3), donacionOrigen, donante);

        d1.setEstadoActual(new Entregada());
        necesidad.recibir(d1);
        d2.setEstadoActual(new Entregada());
        necesidad.recibir(d2);
        d3.setEstadoActual(new Entregada());
        necesidad.recibir(d3);

        assertEquals(20, necesidad.getEtapaActual().getCantidadRecibida());
        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void soloCuentaEntregadasAunqueHayaOtrosEstadosVinculados() {
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA, null, "Arroz", subArroz, 5, LocalDate.now());
        List<EstadoDonacion> estados =
                List.of(
                        new Deposito(),
                        new Asignada(),
                        new ListaParaEntregar(),
                        new EnTraslado(),
                        new EntregaFallida(),
                        new Vencida());
        for (EstadoDonacion estado : estados) {
            DonacionSegmentada pendiente = segmento(10);
            pendiente.setEstadoActual(estado);
            necesidad.nuevaDonacion(pendiente);
        }
        assertEquals(0, necesidad.getEtapaActual().getCantidadRecibida());
        assertFalse(necesidad.estaSatisfecha());

        DonacionSegmentada entregada = segmento(3);
        entregada.setEstadoActual(new Entregada());
        necesidad.nuevaDonacion(entregada);
        assertEquals(3, necesidad.getEtapaActual().getCantidadRecibida());
        assertEquals(2, necesidad.getEtapaActual().cantidadFaltante());
        assertFalse(necesidad.estaSatisfecha());
    }

    @Test
    void confirmarEntregaActualizaCoberturaYConservaElExcedente() {
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA, null, "Arroz", subArroz, 5, LocalDate.now());
        DonacionSegmentada donacion = segmento(8);
        donacion.setEstadoActual(new EnTraslado());
        necesidad.nuevaDonacion(donacion);
        assertEquals(0, necesidad.getEtapaActual().getCantidadRecibida());
        assertFalse(necesidad.estaSatisfecha());

        donacion.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.ENTREGAR, "Recepción confirmada"));

        assertEquals(8, necesidad.getEtapaActual().getCantidadRecibida());
        assertEquals(1, necesidad.getEtapaActual().getDonaciones().size());
        assertTrue(necesidad.estaSatisfecha());
    }

    @Test
    void compromisoIncluyeVinculadasAunqueFallenYExcluyeVencidas() {
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA, null, "Arroz", subArroz, 5, LocalDate.now());
        DonacionSegmentada primera = segmento(4);
        primera.setEstadoActual(new Asignada());
        necesidad.nuevaDonacion(primera);
        assertEquals(4, necesidad.getEtapaActual().getCantidadComprometida());
        assertTrue(necesidad.admiteNuevasAsignaciones());
        DonacionSegmentada segunda = segmento(5);
        segunda.setEstadoActual(new Asignada());
        necesidad.nuevaDonacion(segunda);
        assertEquals(9, necesidad.getEtapaActual().getCantidadComprometida());
        assertFalse(necesidad.admiteNuevasAsignaciones());
        assertFalse(necesidad.estaSatisfecha());
        primera.setEstadoActual(new EnTraslado());
        primera.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.FALLAR_ENTREGA, "Falló"));
        assertEquals(9, necesidad.getEtapaActual().getCantidadComprometida());
        primera.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.VOLVER_A_DEPOSITO, "Retorno"));
        assertEquals(9, necesidad.getEtapaActual().getCantidadComprometida());
        primera.aplicarEvento(new EventoDonacion(null, TipoTransicionDonacion.VENCER, "Venció"));
        assertEquals(5, necesidad.getEtapaActual().getCantidadComprometida());
        assertFalse(necesidad.admiteNuevasAsignaciones());
        segunda.setEstadoActual(new Vencida());
        assertEquals(0, necesidad.getEtapaActual().getCantidadComprometida());
        assertTrue(necesidad.admiteNuevasAsignaciones());
        primera.aplicarEvento(
                new EventoDonacion(null, TipoTransicionDonacion.RESTAURAR, "Restaurada"));
        assertEquals(4, necesidad.getEtapaActual().getCantidadComprometida());
    }

    @Test
    void siguientePeriodoNoArrastraCompromisosNiRecepciones() {
        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.RECURRENTE,
                        new Periodo(TipoPeriodo.SEMANA, 1),
                        "Arroz semanal",
                        subArroz,
                        5,
                        LocalDate.now().minusWeeks(1));
        DonacionSegmentada entregada = segmento(9);
        entregada.setEstadoActual(new Entregada());
        necesidad.nuevaDonacion(entregada);
        assertFalse(necesidad.admiteNuevasAsignaciones());
        necesidad.crearNuevaEtapa();
        assertEquals(9, necesidad.getEtapas().getFirst().getCantidadComprometida());
        assertEquals(9, necesidad.getEtapas().getFirst().getCantidadRecibida());
        assertEquals(0, necesidad.getEtapaActual().getCantidadComprometida());
        assertEquals(0, necesidad.getEtapaActual().getCantidadRecibida());
        assertEquals(5, necesidad.getEtapaActual().getCantidadObjetivo());
        assertTrue(necesidad.admiteNuevasAsignaciones());
        assertFalse(necesidad.estaSatisfecha());
    }

    private DonacionSegmentada segmento(double cantidad) {
        Bien bien = crearBien("Arroz", cantidad, subArroz);
        DonacionCargada origen = new DonacionCargada("Arroz", List.of(bien));
        return new DonacionSegmentada(subArroz, List.of(bien), origen, donante);
    }

    private Bien crearBien(String nombre, Double cantidad, SubCategoria subCategoria) {

        return new Bien(nombre, null, null, "Descripción", null, cantidad, subCategoria, 1.0, 0.5);
    }
}
