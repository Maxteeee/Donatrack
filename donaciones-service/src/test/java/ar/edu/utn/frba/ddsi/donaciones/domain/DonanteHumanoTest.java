package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonanteHumano;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.FechaNacimiento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.MedioDeContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.Genero;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

public class DonanteHumanoTest {

    private Direccion direccionValida() {
        return new Direccion(
                null, "Siempreviva", "123", "Springfield", "Buenos Aires", -34.6037, -58.3816);
    }

    private FechaNacimiento fechaValida() {
        return new FechaNacimiento(LocalDate.of(2000, 1, 1));
    }

    @Test
    void noSePuedeCrearSinMediosDeContacto() {
        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteHumano(
                                new ArrayList<>(),
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }

    @Test
    void noSePuedeCrearSinEmail() {
        MedioDeContacto telefono = new MedioDeContacto("1234567890", TipoMedio.TELEFONO);
        List<MedioDeContacto> soloTelefono = List.of(telefono);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteHumano(
                                soloTelefono,
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }

    @Test
    void noSePuedeCrearSinMedioDefault() {
        MedioDeContacto email = new MedioDeContacto("juan@email.com", TipoMedio.EMAIL);
        List<MedioDeContacto> conEmail = List.of(email);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteHumano(
                                conEmail,
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }

    @Test
    void noSePuedeCrearConDosDefault() {
        MedioDeContacto email = new MedioDeContacto("juan@email.com", TipoMedio.EMAIL, true);
        MedioDeContacto telefono = new MedioDeContacto("1234567890", TipoMedio.TELEFONO, true);
        List<MedioDeContacto> conDosDefault = List.of(email, telefono);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        new DonanteHumano(
                                conDosDefault,
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }

    @Test
    void sePuedeCrearConEmailYDefault() {
        MedioDeContacto email = new MedioDeContacto("juan@email.com", TipoMedio.EMAIL, true);
        List<MedioDeContacto> conEmail = List.of(email);

        assertDoesNotThrow(
                () ->
                        new DonanteHumano(
                                conEmail,
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }

    @Test
    void sePuedeCrearConEmailDefaultYTelefono() {
        MedioDeContacto email = new MedioDeContacto("juan@email.com", TipoMedio.EMAIL, true);
        MedioDeContacto telefono = new MedioDeContacto("1234567890", TipoMedio.TELEFONO, false);
        List<MedioDeContacto> medios = List.of(email, telefono);

        assertDoesNotThrow(
                () ->
                        new DonanteHumano(
                                medios,
                                TipoDocumento.DNI,
                                "12345678",
                                "Juan",
                                "Perez",
                                fechaValida(),
                                Genero.MASCULINO,
                                direccionValida()));
    }
}
