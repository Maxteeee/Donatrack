package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoEntidadBeneficiaria;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class EntidadBeneficiariaTest {

    private EntidadBeneficiaria entidad;
    private SubCategoria subCategoria;

    @BeforeEach
    void setUp() {

        entidad =
                new EntidadBeneficiaria(
                        "Escuela Rural 123",
                        new Direccion(
                                null,
                                "Calle Falsa",
                                "123",
                                "Buenos Aires",
                                "Buenos Aires",
                                -34.6037,
                                -58.3816),
                        new MedioDeContacto("123456789", TipoMedio.TELEFONO),
                        List.of(),
                        TipoEntidadBeneficiaria.ESCUELA);

        subCategoria =
                new SubCategoria(
                        "Sillas",
                        new Categoria("Mobiliario"),
                        TipoBien.SIMPLE,
                        UnidadMedida.UNIDADES);
    }

    @Test
    void shouldRegisterNeedCorrectly() {

        Necesidad necesidad =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Necesitamos sillas",
                        subCategoria,
                        10,
                        LocalDate.now());

        entidad.registrarNecesidad(necesidad);

        assertEquals(1, entidad.getNecesidades().size());
        assertTrue(entidad.getNecesidades().contains(necesidad));
    }
}
