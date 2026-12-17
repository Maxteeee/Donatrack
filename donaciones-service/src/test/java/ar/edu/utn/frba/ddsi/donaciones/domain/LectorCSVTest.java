package ar.edu.utn.frba.ddsi.donaciones.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LectorCSVTest {

    private final LectorCSV lectorCSV = new LectorCSV();

    @ParameterizedTest
    @ValueSource(strings = {"TipoPersona", "\"TipoPersona\"", "Email,TipoPersona"})
    @DisplayName("Debe ignorar el BOM UTF-8 antes de interpretar el encabezado")
    void leer_ConBomUtf8_ImportaDonante(String primeraColumna) {
        boolean emailPrimero = primeraColumna.startsWith("Email,");
        String csv =
                "\uFEFF"
                        + primeraColumna
                        + ",TipoDoc,Documento,Nombre/Razón Social,"
                        + (emailPrimero ? "" : "Email,")
                        + "Teléfono\r\n"
                        + (emailPrimero ? "juan@mail.com," : "")
                        + "HUMANA,DNI,12345678,Juan Pérez,"
                        + (emailPrimero ? "" : "juan@mail.com,")
                        + "+5411123456\r\n";

        LectorCSV.ResultadoLectura resultado =
                lectorCSV.leer(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));

        assertTrue(resultado.errores().isEmpty());
        assertEquals(1, resultado.donantes().size());
        DonanteHumano humano =
                assertInstanceOf(DonanteHumano.class, resultado.donantes().getFirst());
        assertEquals("12345678", humano.getDocumento());
        assertEquals("Pérez", humano.getApellido());
        assertEquals("juan@mail.com", humano.getMedioDefault().getValor());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "\uFEFF"})
    @DisplayName("Debe rechazar archivos donde realmente falta TipoPersona, con o sin BOM")
    void leer_SinTipoPersona_RechazaArchivo(String prefijo) {
        String csv = prefijo + "TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono\n";

        BusinessRuleException error =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                lectorCSV.leer(
                                        new ByteArrayInputStream(
                                                csv.getBytes(StandardCharsets.UTF_8))));

        assertEquals("El archivo CSV no tiene las columnas: TipoPersona", error.getMessage());
    }

    @Test
    @DisplayName("Debe parsear un CSV instanciando Humano y Jurídico con sus atributos correctos")
    void extraerDatos_FormatoCorrecto_RetornaListaDeDonantes() {
        String csvSimulado =
                """
                TipoPersona,TipoDoc,Documento,Nombre/Razón Social,Email,Teléfono
                HUMANA,DNI,12345678,Juan Plasma,plasmatico@mail.com,+5411123456
                JURIDICA,CUIT,30123456789,Arcos S.A.,contacto@arcos.com,
                """;

        InputStream inputStream =
                new ByteArrayInputStream(csvSimulado.getBytes(StandardCharsets.UTF_8));

        List<Donante> resultados = lectorCSV.extraerDatos(inputStream);

        assertEquals(2, resultados.size(), "Debe haber ignorado la cabecera y leído 2 registros");

        Donante primerDonante = resultados.getFirst();
        assertInstanceOf(
                DonanteHumano.class, primerDonante, "El primer registro debe ser DonanteHumano");
        DonanteHumano humano = (DonanteHumano) primerDonante;

        assertEquals("12345678", humano.getDocumento());
        assertEquals(TipoDocumento.DNI, humano.getTipoDocumento());
        assertEquals("Juan", humano.getNombre());
        assertEquals("Plasma", humano.getApellido());

        assertNotNull(humano.getMedioDefault());
        assertEquals("plasmatico@mail.com", humano.getMedioDefault().getValor());
        assertEquals(TipoMedio.EMAIL, humano.getMedioDefault().getTipo());

        assertEquals(
                2,
                humano.getMediosDeContacto().size(),
                "El humano debe tener 2 medios en la lista");
        assertEquals(TipoMedio.TELEFONO, humano.getMediosDeContacto().get(1).getTipo());
        assertEquals("+5411123456", humano.getMediosDeContacto().get(1).getValor());

        Donante segundoDonante = resultados.get(1);
        assertInstanceOf(
                DonanteJuridico.class,
                segundoDonante,
                "El segundo registro debe ser DonanteJuridico");
        DonanteJuridico juridico = (DonanteJuridico) segundoDonante;

        assertEquals("30123456789", juridico.getDocumento());
        assertEquals(TipoDocumento.CUIT, juridico.getTipoDocumento());
        assertEquals("Arcos S.A.", juridico.getRazonSocial());

        assertNotNull(juridico.getMedioDefault());
        assertEquals("contacto@arcos.com", juridico.getMedioDefault().getValor());

        assertEquals(
                1,
                juridico.getMediosDeContacto().size(),
                "El jurídico debe tener solo 1 medio en la lista");
        assertEquals("contacto@arcos.com", juridico.getMediosDeContacto().getFirst().getValor());

        assertNotNull(juridico.getRepresentantes(), "La lista de representantes no debe ser nula");
        assertEquals(
                1,
                juridico.getRepresentantes().size(),
                "Debe tener 1 representante asignado desde el CSV");
        assertEquals(
                "contacto@arcos.com",
                juridico.getRepresentantes().getFirst().getMedioPreferido().getValor());
    }

    @Test
    @DisplayName("Debe parsear correctamente aunque las columnas vengan en distinto orden")
    void extraerDatos_ColumnasDesordenadas_FuncionaCorrectamente() {
        String csvSimulado =
                """
                Email,Documento,Teléfono,TipoPersona,Nombre/Razón Social,TipoDoc
                plasmatico@mail.com,12345678,+5411123456,HUMANA,Juan Plasma,DNI
                """;

        InputStream inputStream =
                new ByteArrayInputStream(csvSimulado.getBytes(StandardCharsets.UTF_8));

        List<Donante> resultados = lectorCSV.extraerDatos(inputStream);

        assertEquals(1, resultados.size());

        DonanteHumano humano = (DonanteHumano) resultados.getFirst();

        assertEquals("12345678", humano.getDocumento());
        assertEquals("Juan", humano.getNombre());
        assertEquals("plasmatico@mail.com", humano.getMedioDefault().getValor());
    }
}
