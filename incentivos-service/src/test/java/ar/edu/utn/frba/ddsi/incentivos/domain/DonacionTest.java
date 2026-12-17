package ar.edu.utn.frba.ddsi.incentivos.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Bien;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Donacion;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class DonacionTest {

    private Donacion donacion;

    @BeforeEach
    void setUp() {
        Bien bien1 = new Bien(null, "Arroz", 10.0, "Alimentos", "No Perecedero", null);
        Bien bien2 = new Bien(null, "Leche", 5.0, "Alimentos", "Lacteo", null);
        Bien bien3 = new Bien(null, "Remera", 2.0, "Ropa", "Verano", null);
        donacion = new Donacion(123L, LocalDate.now(), List.of(bien1, bien2, bien3), 1L);
    }

    @Test
    void marcarExitosa_cambiaElEstadoYAsignaOrganizacion() {
        assertFalse(donacion.isExitosa());
        assertNull(donacion.getOrganizacionAyudada());

        donacion.marcarExitosa(1L, LocalDate.now());

        assertTrue(donacion.isExitosa());
        assertEquals(1L, donacion.getOrganizacionAyudada().getEntidadId());
    }

    @Test
    void totalBienes_sumaCorrectamenteLasCantidadesDeTodosLosBienes() {
        assertEquals(17.0, donacion.totalBienes());
    }

    @Test
    void categorias_devuelveListaDeCategoriasSinDuplicados() {
        List<String> categorias = donacion.categorias();

        assertEquals(2, categorias.size());
        assertTrue(categorias.containsAll(List.of("Alimentos", "Ropa")));
    }
}
