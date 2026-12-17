package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import org.junit.jupiter.api.Test;

class CategoriaTest {

    @Test
    void testCrearCategoriaNombreNuloOVacioLanzaExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> new Categoria(null));
        assertThrows(IllegalArgumentException.class, () -> new Categoria("   "));
    }

    @Test
    void testCategoriaEqualsYHashCode() {
        Categoria cat1 = new Categoria("Ropa");
        Categoria cat2 = new Categoria("Ropa");
        Categoria cat3 = new Categoria("Salud");

        assertEquals(cat1, cat2);
        assertNotEquals(cat1, cat3);
        assertEquals(cat1.hashCode(), cat2.hashCode());
    }

    @Test
    void testSubCategoriaSinPadreLanzaExcepcion() {
        assertThrows(
                BusinessRuleException.class,
                () ->
                        new SubCategoria(
                                "Fideos", null, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS));
    }

    @Test
    void testSubCategoriaEqualsBasadoEnNombreYPadre() {
        Categoria cat1 = new Categoria("Alimentos");
        Categoria cat2 = new Categoria("Limpieza");

        SubCategoria sub1 =
                new SubCategoria("Producto X", cat1, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);

        SubCategoria sub2 =
                new SubCategoria("Producto X", cat1, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);

        SubCategoria sub3 =
                new SubCategoria("Producto X", cat2, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);

        assertEquals(sub1, sub2);
        assertNotEquals(sub1, sub3);
    }
}
