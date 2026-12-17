package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import java.util.List;
import org.junit.jupiter.api.Test;

class DonacionesSegmentadasTest {

    private final Donante donante = mock(Donante.class);

    @Test
    void testGetCantidadTotalSumaBienesCorrectamente() {

        SubCategoria subCat =
                new SubCategoria(
                        "Harina",
                        new Categoria("Alimentos"),
                        TipoBien.SIMPLE,
                        UnidadMedida.KILOGRAMOS);

        Bien b1 = new Bien("Harina A", null, null, "Descripción", null, 5.0, subCat, 1.0, 0.5);

        Bien b2 = new Bien("Harina B", null, null, "Descripción", null, 12.0, subCat, 1.0, 0.5);

        DonacionCargada donacionOrigen =
                new DonacionCargada("Materiales de construccion", List.of(b1, b2));

        DonacionSegmentada ds =
                new DonacionSegmentada(subCat, List.of(b1, b2), donacionOrigen, donante);

        assertEquals(17.0, ds.getCantidadTotal());
    }

    @Test
    void testCrearSinSubCategoriaLanzaExcepcion() {

        SubCategoria subCat =
                new SubCategoria("S", new Categoria("C"), TipoBien.SIMPLE, UnidadMedida.UNIDADES);

        Bien b1 = new Bien("Bien", null, null, "D", null, 1.0, subCat, 1.0, 0.5);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonacionSegmentada(
                                null,
                                List.of(b1),
                                new DonacionCargada("Donacion test", List.of(b1)),
                                donante));
    }
}
