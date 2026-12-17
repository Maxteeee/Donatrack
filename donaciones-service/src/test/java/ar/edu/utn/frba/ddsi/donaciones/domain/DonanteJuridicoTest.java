package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteJuridico;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.MedioDeContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Representante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoJuridico;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class DonanteJuridicoTest {

    private Rubro rubro = new Rubro("Tecnologia");

    @Test
    void noSePuedeCrearSinMediosDeContacto() {

        MedioDeContacto medioRepresentante =
                new MedioDeContacto("rep@email.com", TipoMedio.EMAIL, true);

        List<Representante> reps = List.of(new Representante(List.of(medioRepresentante)));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteJuridico(
                                new ArrayList<>(),
                                TipoDocumento.CUIT,
                                "30123456789",
                                "Mi Empresa SA",
                                rubro,
                                TipoJuridico.EMPRESA,
                                reps));
    }

    @Test
    void noSePuedeCrearSinRepresentantes() {
        MedioDeContacto mail = new MedioDeContacto("empresa@email.com", TipoMedio.EMAIL, true);
        List<MedioDeContacto> medios = List.of(mail);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteJuridico(
                                medios,
                                TipoDocumento.CUIT,
                                "30123456789",
                                "Mi Empresa SA",
                                rubro,
                                TipoJuridico.EMPRESA,
                                new ArrayList<>()));
    }

    @Test
    void noSePuedeCrearSinMedioDefault() {
        MedioDeContacto mail = new MedioDeContacto("empresa@email.com", TipoMedio.EMAIL);
        List<MedioDeContacto> medios = List.of(mail);

        MedioDeContacto medioRepresentante =
                new MedioDeContacto("rep@email.com", TipoMedio.EMAIL, true);

        List<Representante> reps = List.of(new Representante(List.of(medioRepresentante)));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteJuridico(
                                medios,
                                TipoDocumento.CUIT,
                                "30123456789",
                                "Mi Empresa SA",
                                rubro,
                                TipoJuridico.EMPRESA,
                                reps));
    }

    @Test
    void noSePuedeCrearConDosDefault() {
        MedioDeContacto mail1 = new MedioDeContacto("empresa@email.com", TipoMedio.EMAIL, true);
        MedioDeContacto mail2 = new MedioDeContacto("empresa2@email.com", TipoMedio.EMAIL, true);
        List<MedioDeContacto> medios = List.of(mail1, mail2);

        MedioDeContacto medioRepresentante =
                new MedioDeContacto("rep@email.com", TipoMedio.EMAIL, true);

        List<Representante> reps = List.of(new Representante(List.of(medioRepresentante)));

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteJuridico(
                                medios,
                                TipoDocumento.CUIT,
                                "30123456789",
                                "Mi Empresa SA",
                                rubro,
                                TipoJuridico.EMPRESA,
                                reps));
    }

    @Test
    void sePuedeCrearCorrectamente() {

        MedioDeContacto mail = new MedioDeContacto("empresa@email.com", TipoMedio.EMAIL, true);

        List<MedioDeContacto> medios = List.of(mail);

        MedioDeContacto medioRepresentante =
                new MedioDeContacto("rep@email.com", TipoMedio.EMAIL, true);

        List<Representante> reps = List.of(new Representante(List.of(medioRepresentante)));

        assertDoesNotThrow(
                () ->
                        new DonanteJuridico(
                                medios,
                                TipoDocumento.CUIT,
                                "30123456789",
                                "Mi Empresa SA",
                                rubro,
                                TipoJuridico.EMPRESA,
                                reps));
    }
}
