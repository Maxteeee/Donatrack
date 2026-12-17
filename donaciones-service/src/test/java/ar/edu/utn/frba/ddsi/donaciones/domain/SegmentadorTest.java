package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.Deposito;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class SegmentadorTest {

    private static final Double PESO_VALIDO = 1.0;
    private static final Double VOLUMEN_VALIDO = 0.5;

    private final Segmentador segmentador = new Segmentador();
    private final Donante donante = mock(Donante.class);

    private final Categoria catAlimentos = new Categoria("Alimentos");

    private final Categoria catVestimenta = new Categoria("Vestimenta");

    private final Categoria catMobiliario = new Categoria("Mobiliario");

    private final SubCategoria subcFideosSecos =
            new SubCategoria(
                    "Fideos Secos", catAlimentos, TipoBien.PERECEDERO, UnidadMedida.GRAMOS);

    private final SubCategoria subcArroz =
            new SubCategoria("Arroz", catAlimentos, TipoBien.SIMPLE, UnidadMedida.GRAMOS);

    private final SubCategoria subcCamperas =
            new SubCategoria(
                    "Campera de Abrigo", catVestimenta, TipoBien.SIMPLE, UnidadMedida.UNIDADES);

    private final SubCategoria subcSillas =
            new SubCategoria("Sillas", catMobiliario, TipoBien.CON_ESTADO, UnidadMedida.UNIDADES);

    private final LocalDate vto2027 = LocalDate.of(2027, 1, 1);

    private final LocalDate vto2028 = LocalDate.of(2028, 6, 1);

    private final Bien bien1 = crearBien("Fideos Don Vicente", null, vto2027, 5.0, subcFideosSecos);

    private final Bien bien2 = crearBien("Arroz Gallo", null, null, 2.0, subcArroz);

    private final Bien bien3 = crearBien("Fideos Matarazzo", null, vto2028, 3.0, subcFideosSecos);

    private final Bien bien4 = crearBien("Campera de abrigo azul", null, null, 1.0, subcCamperas);

    @Test
    void segmentadorDevuelveLasDonacionesSegmentadas() {

        DonacionCargada donacionCargada =
                new DonacionCargada("Donacion de prueba", List.of(bien1, bien2, bien3, bien4));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacionCargada);

        assertEquals(4, resultado.size());

        assertTrue(resultado.stream().anyMatch(d -> d.getSubCategoria().equals(subcFideosSecos)));

        assertTrue(resultado.stream().anyMatch(d -> d.getSubCategoria().equals(subcArroz)));

        assertTrue(resultado.stream().anyMatch(d -> d.getSubCategoria().equals(subcCamperas)));
    }

    @Test
    void segmentadorAgrupaPerecederosPorFechaDeVencimiento() {

        DonacionCargada donacionCargada =
                new DonacionCargada("Donacion de prueba", List.of(bien1, bien2, bien3, bien4));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacionCargada);

        List<DonacionSegmentada> segmentadasFideos =
                resultado.stream()
                        .filter(d -> d.getSubCategoria().equals(subcFideosSecos))
                        .toList();

        assertEquals(2, segmentadasFideos.size());

        assertTrue(segmentadasFideos.stream().allMatch(d -> d.getBienes().size() == 1));
    }

    @Test
    void bienesPerecederosConDistintaFechaGeneranDonacionesSeparadas() {

        Bien fideosVto2027 = crearBien("Fideos Don Vicente", null, vto2027, 10.0, subcFideosSecos);

        Bien fideosVto2028 = crearBien("Fideos Matarazzo", null, vto2028, 5.0, subcFideosSecos);

        DonacionCargada donacion =
                new DonacionCargada(
                        "Fideos con distinto vencimiento", List.of(fideosVto2027, fideosVto2028));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacion);

        assertEquals(2, resultado.size());
    }

    @Test
    void bienesPerecederosConMismaFechaGeneranUnaDonacion() {

        Bien fideosVto2027a = crearBien("Fideos Don Vicente", null, vto2027, 10.0, subcFideosSecos);

        Bien fideosVto2027b = crearBien("Fideos Matarazzo", null, vto2027, 5.0, subcFideosSecos);

        DonacionCargada donacion =
                new DonacionCargada(
                        "Fideos con mismo vencimiento", List.of(fideosVto2027a, fideosVto2027b));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacion);

        assertEquals(1, resultado.size());
    }

    @Test
    void bienesConDistintoEstadoGeneranDonacionesSeparadas() {

        Bien sillaNueva = crearBien("Silla nueva", false, null, 3.0, subcSillas);

        Bien sillaUsada = crearBien("Silla usada", true, null, 2.0, subcSillas);

        DonacionCargada donacion =
                new DonacionCargada("Sillas nuevas y usadas", List.of(sillaNueva, sillaUsada));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacion);

        assertEquals(2, resultado.size());
    }

    @Test
    void bienesConMismoEstadoGeneranUnaDonacion() {

        Bien sillaUsada1 = crearBien("Silla de oficina usada", true, null, 6.0, subcSillas);

        Bien sillaUsada2 = crearBien("Silla gamer usada", true, null, 1.0, subcSillas);

        DonacionCargada donacion =
                new DonacionCargada("Sillas todas usadas", List.of(sillaUsada1, sillaUsada2));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacion);

        assertEquals(1, resultado.size());
        assertEquals(2, resultado.getFirst().getBienes().size());
    }

    @Test
    void loteMixtoSeSegmentaYQuedaEnDepositoConSusFotos() {
        SubCategoria subcMesas =
                new SubCategoria(
                        "Mesas", catMobiliario, TipoBien.CON_ESTADO, UnidadMedida.UNIDADES);
        SubCategoria subcConservas =
                new SubCategoria(
                        "Conservas", catAlimentos, TipoBien.PERECEDERO, UnidadMedida.UNIDADES);

        Bien sillaUsada = crearBien("Silla usada", true, null, 6.0, subcSillas);
        Bien mesaNueva = crearBien("Mesa nueva", false, null, 1.0, subcMesas);
        Bien fideos = crearBien("Fideos secos", null, vto2027, 100.0, subcFideosSecos);
        Bien conservas = crearBien("Conservas", null, vto2027, 50.0, subcConservas);
        sillaUsada.setFoto("/imagenes/bienes/silla.png");

        DonacionCargada donacion =
                new DonacionCargada(
                        "Lote mixto de recepción",
                        List.of(sillaUsada, mesaNueva, fideos, conservas));

        List<DonacionSegmentada> resultado = segmentador.segmentar(donante, donacion);

        assertEquals(4, resultado.size());
        assertTrue(
                resultado.stream()
                        .allMatch(segmentada -> segmentada.getEstadoActual() instanceof Deposito));
        assertTrue(
                resultado.stream()
                        .flatMap(segmentada -> segmentada.getBienes().stream())
                        .anyMatch(bien -> "/imagenes/bienes/silla.png".equals(bien.getFoto())));
        assertEquals(
                157.0, resultado.stream().mapToDouble(DonacionSegmentada::getCantidadTotal).sum());
    }

    @Test
    void lanzaExcepcionSiDonacionCargadaEsNula() {

        assertThrows(IllegalArgumentException.class, () -> segmentador.segmentar(donante, null));
    }

    private Bien crearBien(
            String nombre,
            Boolean usado,
            LocalDate fechaVencimiento,
            Double cantidad,
            SubCategoria subCategoria) {

        return new Bien(
                nombre,
                usado,
                fechaVencimiento,
                "Descripcion",
                null,
                cantidad,
                subCategoria,
                PESO_VALIDO,
                VOLUMEN_VALIDO);
    }
}
