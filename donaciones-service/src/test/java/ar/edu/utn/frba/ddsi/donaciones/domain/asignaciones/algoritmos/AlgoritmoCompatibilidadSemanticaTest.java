package ar.edu.utn.frba.ddsi.donaciones.domain.asignaciones.algoritmos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.CandidatoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

public class AlgoritmoCompatibilidadSemanticaTest {

    private final Donante donante = mock(Donante.class);

    @Test
    void rankeaPriorizandoMayorCompatibilidad() {

        Categoria categoria = new Categoria("Alimentos");

        SubCategoria subCategoria =
                new SubCategoria(
                        "Perecederos", categoria, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);

        Bien arroz =
                new Bien(
                        "Arroz",
                        null,
                        LocalDate.now().plusDays(10),
                        "Arroz blanco",
                        null,
                        100.0,
                        subCategoria,
                        1.0,
                        0.5);

        Bien arroz_integral =
                new Bien(
                        "Arroz integral",
                        null,
                        LocalDate.now().plusDays(10),
                        "Arroz integral piola",
                        null,
                        100.0,
                        subCategoria,
                        1.0,
                        0.5);

        DonacionCargada donacionCargada =
                new DonacionCargada("Buena donacion", List.of(arroz, arroz_integral));

        DonacionSegmentada donacion =
                new DonacionSegmentada(subCategoria, List.of(arroz), donacionCargada, donante);

        Periodo periodo = mock(Periodo.class);

        Necesidad necesidadCompatible =
                new Necesidad(
                        TipoNecesidad.EXTRAORDINARIA,
                        null,
                        "Arroz",
                        subCategoria,
                        100.0,
                        LocalDate.now());

        Necesidad necesidadMenosCompatible =
                new Necesidad(
                        TipoNecesidad.RECURRENTE,
                        periodo,
                        "Medicamentos",
                        subCategoria,
                        500.0,
                        null);

        EntidadBeneficiaria entidad1 =
                new EntidadBeneficiaria(
                        "Entidad 1",
                        new Direccion(
                                null,
                                "Calle 1",
                                "123",
                                "Buenos Aires",
                                "Buenos Aires",
                                -34.6037,
                                -58.3816),
                        new MedioDeContacto("111111111", TipoMedio.TELEFONO),
                        List.of(),
                        TipoEntidadBeneficiaria.COMEDOR);

        entidad1.registrarNecesidad(necesidadCompatible);

        EntidadBeneficiaria entidad2 =
                new EntidadBeneficiaria(
                        "Entidad 2",
                        new Direccion(
                                null,
                                "Calle 2",
                                "456",
                                "Buenos Aires",
                                "Buenos Aires",
                                -34.6037,
                                -58.3816),
                        new MedioDeContacto("222222222", TipoMedio.TELEFONO),
                        List.of(),
                        TipoEntidadBeneficiaria.COMEDOR);

        entidad2.registrarNecesidad(necesidadMenosCompatible);

        AlgoritmoCompatibilidadSemantica algoritmo =
                new AlgoritmoCompatibilidadSemantica(
                        List.of(
                                new PesoRegla(new ReglaTextual(), 0.4),
                                new PesoRegla(new ReglaCoberturaVolumen(), 0.3),
                                new PesoRegla(new ReglaTipoNecesidad(), 0.3)));

        Ranking ranking =
                algoritmo.rankear(
                        donacion,
                        List.of(
                                new CandidatoMatchmaking(necesidadCompatible, entidad1),
                                new CandidatoMatchmaking(necesidadMenosCompatible, entidad2)));

        assertEquals(2, ranking.getEntradas().size());

        assertEquals(entidad1, ranking.getEntradas().getFirst().getEntidadBeneficiaria());
    }

    @Test
    void devuelveNombreCorrecto() {

        AlgoritmoCompatibilidadSemantica algoritmo =
                new AlgoritmoCompatibilidadSemantica(
                        List.of(
                                new PesoRegla(new ReglaTextual(), 0.4),
                                new PesoRegla(new ReglaCoberturaVolumen(), 0.3),
                                new PesoRegla(new ReglaTipoNecesidad(), 0.3)));

        assertEquals("Compatibilidad Semantica", algoritmo.nombre());
    }
}
