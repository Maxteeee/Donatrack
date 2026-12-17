package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class BienTest {

    private final Categoria categoriaMock = new Categoria("Alimentos");

    private static final Double PESO_VALIDO = 1.0;
    private static final Double VOLUMEN_VALIDO = 0.5;

    private final SubCategoria subCategoriaPerecedero =
            new SubCategoria("Fideos", categoriaMock, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);

    private final SubCategoria subCategoriaConEstado =
            new SubCategoria("Ropa", categoriaMock, TipoBien.CON_ESTADO, UnidadMedida.UNIDADES);

    private final SubCategoria subCategoriaSimple =
            new SubCategoria("Muebles", categoriaMock, TipoBien.SIMPLE, UnidadMedida.UNIDADES);

    @Test
    void crearBienPerecedero_Valido_NoLanzaExcepcion() {
        assertDoesNotThrow(
                () ->
                        new Bien(
                                "Paquete de fideos",
                                null,
                                LocalDate.now().plusDays(10),
                                "Descripción",
                                "foto.jpg",
                                5.0,
                                subCategoriaPerecedero,
                                PESO_VALIDO,
                                VOLUMEN_VALIDO));
    }

    @Test
    void crearBienPerecedero_Vencido_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Leche",
                                        null,
                                        LocalDate.now().minusDays(1),
                                        "Descripción",
                                        "foto.jpg",
                                        2.0,
                                        subCategoriaPerecedero,
                                        PESO_VALIDO,
                                        VOLUMEN_VALIDO));

        assertEquals("La fecha de vencimiento no puede ser anterior a hoy", exception.getMessage());
        assertEquals("fechaVencimiento", exception.getCampo());
    }

    @Test
    void crearBienConEstado_Valido_NoLanzaExcepcion() {
        assertDoesNotThrow(
                () ->
                        new Bien(
                                "Ropa",
                                true,
                                null,
                                "Descripción",
                                "foto.jpg",
                                10.0,
                                subCategoriaConEstado,
                                PESO_VALIDO,
                                VOLUMEN_VALIDO));
    }

    @Test
    void crearBienConEstado_SinEstado_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Zapatillas",
                                        null,
                                        null,
                                        "Descripción",
                                        "foto.jpg",
                                        1.0,
                                        subCategoriaConEstado,
                                        PESO_VALIDO,
                                        VOLUMEN_VALIDO));

        assertEquals("Se debe especificar si el bien está usado", exception.getMessage());
    }

    @Test
    void crearBienSimple_ConVencimientoOEstado_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Mesa",
                                        false,
                                        LocalDate.now().plusDays(5),
                                        "Descripción",
                                        "foto.jpg",
                                        1.0,
                                        subCategoriaSimple,
                                        PESO_VALIDO,
                                        VOLUMEN_VALIDO));

        assertEquals("Un bien simple no puede tener vencimiento ni estado", exception.getMessage());
    }

    @Test
    void crearBien_CantidadInvalida_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Silla",
                                        null,
                                        null,
                                        "Descripción",
                                        "foto.jpg",
                                        0.0,
                                        subCategoriaSimple,
                                        PESO_VALIDO,
                                        VOLUMEN_VALIDO));

        assertEquals("La cantidad debe ser mayor a 0", exception.getMessage());
    }

    @Test
    void crearBien_PesoInvalido_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Silla",
                                        null,
                                        null,
                                        "Descripción",
                                        "foto.jpg",
                                        1.0,
                                        subCategoriaSimple,
                                        0.0,
                                        0.5));

        assertEquals("El peso debe ser mayor a 0", exception.getMessage());
    }

    @Test
    void crearBien_VolumenInvalido_LanzaExcepcion() {
        BusinessRuleException exception =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                new Bien(
                                        "Silla",
                                        null,
                                        null,
                                        "Descripción",
                                        "foto.jpg",
                                        1.0,
                                        subCategoriaSimple,
                                        1.0,
                                        0.0));

        assertEquals("El volumen debe ser mayor a 0", exception.getMessage());
    }
}
