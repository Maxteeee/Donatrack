package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class DonacionesCargadasTest {

    @Test
    void testCrearDonacionCargadaValida() {
        SubCategoria subCat =
                new SubCategoria(
                        "Leche", new Categoria("Alimentos"), TipoBien.SIMPLE, UnidadMedida.LITROS);

        Bien bien =
                new Bien("Leche Entera", null, null, "Descripción", null, 10.0, subCat, 1.0, 0.5);

        DonacionCargada donacion = new DonacionCargada("Donación Mensual", List.of(bien));

        assertEquals("Donación Mensual", donacion.getDescripcion());
        assertEquals(1, donacion.getBienes().size());
    }

    @Test
    void testCrearSinDescripcionOSinBienesLanzaExcepcion() {
        List<Bien> listaValida = List.of(crearBienGenerico());

        assertThrows(IllegalArgumentException.class, () -> new DonacionCargada(null, listaValida));

        assertThrows(IllegalArgumentException.class, () -> new DonacionCargada("Desc", null));

        assertThrows(
                IllegalArgumentException.class,
                () -> new DonacionCargada("Desc", new ArrayList<>()));
    }

    @Test
    void testDefensaDeMutabilidadEnBienes() {
        List<Bien> listaOriginal = new ArrayList<>();
        listaOriginal.add(crearBienGenerico());

        DonacionCargada donacion = new DonacionCargada("Test", listaOriginal);

        listaOriginal.clear();

        assertFalse(donacion.getBienes().isEmpty());
    }

    private Bien crearBienGenerico() {
        SubCategoria sub =
                new SubCategoria(
                        "Generico", new Categoria("Cat"), TipoBien.SIMPLE, UnidadMedida.UNIDADES);

        return new Bien("Bien Genérico", null, null, "Desc", null, 1.0, sub, 1.0, 0.5);
    }
}
