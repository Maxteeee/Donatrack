package ar.edu.utn.frba.ddsi.donaciones.models.entities;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoDocumento;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoJuridico;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoMedio;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Component;

@Component
public class LectorCSV {

    private static final List<String> COLUMNAS_REQUERIDAS =
            List.of(
                    "TipoPersona",
                    "TipoDoc",
                    "Documento",
                    "Nombre/Razón Social",
                    "Email",
                    "Teléfono");

    public record ResultadoLectura(List<Donante> donantes, List<String> errores) {}

    public List<Donante> extraerDatos(InputStream inputStream) {
        return leer(inputStream).donantes();
    }

    public ResultadoLectura leer(InputStream inputStream) {
        List<Donante> registros = new ArrayList<>();
        List<String> errores = new ArrayList<>();

        CSVFormat csvFormat =
                CSVFormat.DEFAULT
                        .builder()
                        .setHeader()
                        .setSkipHeaderRecord(true)
                        .setIgnoreSurroundingSpaces(true)
                        .build();

        try (BufferedReader reader =
                new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            // Excel puede agregar un BOM UTF-8 antes del encabezado, incluso si va entre comillas.
            reader.mark(1);
            if (reader.read() != '\uFEFF') {
                reader.reset();
            }

            try (CSVParser csvParser = new CSVParser(reader, csvFormat)) {
                validarColumnas(csvParser);

                for (CSVRecord csvRecord : csvParser) {
                    try {
                        registros.add(leerFila(csvRecord));
                    } catch (RuntimeException e) {
                        errores.add(
                                "Línea "
                                        + (csvRecord.getRecordNumber() + 1)
                                        + ": "
                                        + e.getMessage());
                    }
                }
            }
        } catch (IOException | UncheckedIOException e) {
            throw new BusinessRuleException(
                    "El archivo CSV no se pudo leer o tiene un formato inválido");
        }

        return new ResultadoLectura(registros, errores);
    }

    private void validarColumnas(CSVParser csvParser) {
        List<String> faltantes =
                COLUMNAS_REQUERIDAS.stream()
                        .filter(columna -> !csvParser.getHeaderMap().containsKey(columna))
                        .toList();
        if (!faltantes.isEmpty()) {
            throw new BusinessRuleException(
                    "El archivo CSV no tiene las columnas: " + String.join(", ", faltantes));
        }
    }

    /** Cursor acotado: mantiene abierto el parser entre lotes, sin acumular el archivo. */
    public Cursor abrir(InputStream archivo, long omitir) {
        try {
            BufferedReader reader =
                    new BufferedReader(
                            new InputStreamReader(
                                    archivo,
                                    StandardCharsets.UTF_8
                                            .newDecoder()
                                            .onMalformedInput(
                                                    java.nio.charset.CodingErrorAction.REPORT)));
            reader.mark(1);
            if (reader.read() != '\uFEFF') reader.reset();
            CSVParser parser =
                    new CSVParser(
                            reader,
                            CSVFormat.DEFAULT
                                    .builder()
                                    .setHeader()
                                    .setSkipHeaderRecord(true)
                                    .setIgnoreSurroundingSpaces(true)
                                    .build());
            try {
                validarColumnas(parser);
                Cursor cursor = new Cursor(parser);
                for (long n = 0; n < omitir; n++) {
                    if (!cursor.registros.hasNext())
                        throw new IllegalArgumentException("Checkpoint inválido");
                    cursor.registros.next();
                }
                return cursor;
            } catch (RuntimeException e) {
                parser.close();
                throw e;
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public record Fila(long numero, Donante donante, String error) {}

    public record Lote(List<Fila> filas, boolean fin) {}

    public class Cursor implements AutoCloseable {
        private final CSVParser parser;
        private final java.util.Iterator<CSVRecord> registros;

        private Cursor(CSVParser parser) {
            this.parser = parser;
            this.registros = parser.iterator();
        }

        public Lote siguiente(int cantidad) {
            List<Fila> filas = new ArrayList<>();
            while (filas.size() < cantidad) {
                if (!registros.hasNext()) return new Lote(filas, true);
                CSVRecord r = registros.next();
                try {
                    Donante d = leerFila(r);
                    String email =
                            d.getMedioDefault()
                                    .getValor()
                                    .trim()
                                    .toLowerCase(java.util.Locale.ROOT);
                    if (email.length() > 255
                            || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
                            || d.nombre().isBlank()
                            || d.nombre().length() > 255)
                        throw new IllegalArgumentException("Nombre o email inválido");
                    if (d.getDocumento().replaceAll("[^0-9A-Za-z]", "").length() > 255
                            || d.getMediosDeContacto().stream()
                                    .anyMatch(m -> m.getValor().length() > 255))
                        throw new IllegalArgumentException("Documento o teléfono demasiado largo");
                    d.getMedioDefault().setValor(email);
                    filas.add(new Fila(r.getRecordNumber(), d, null));
                } catch (RuntimeException e) {
                    String mensaje = e.getMessage() == null ? "Registro inválido" : e.getMessage();
                    filas.add(
                            new Fila(
                                    r.getRecordNumber(),
                                    null,
                                    mensaje.substring(0, Math.min(500, mensaje.length()))));
                }
            }
            return new Lote(filas, false);
        }

        public void close() {
            try {
                parser.close();
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    private Donante leerFila(CSVRecord csvRecord) {
        if (!csvRecord.isConsistent()) {
            throw new BusinessRuleException("La fila no tiene todas las columnas del encabezado");
        }
        String tipoPersona = csvRecord.get("TipoPersona");
        String tipoDocStr = csvRecord.get("TipoDoc");
        String documento = csvRecord.get("Documento");
        String nombreOrazonSocial = csvRecord.get("Nombre/Razón Social");
        String emailStr = csvRecord.get("Email");
        String telefono = csvRecord.get("Teléfono");

        if (emailStr.isBlank()) {
            throw new BusinessRuleException("Falta el email");
        }

        TipoDocumento tipoDoc;
        try {
            tipoDoc = TipoDocumento.valueOf(tipoDocStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessRuleException(
                    "Tipo de documento desconocido (debe ser DNI, CUIL o CUIT)");
        }

        MedioDeContacto email = new MedioDeContacto(emailStr, TipoMedio.EMAIL, true);
        List<MedioDeContacto> listaContactos = new ArrayList<>();
        listaContactos.add(email);

        if (telefono != null && !telefono.isBlank()) {
            listaContactos.add(new MedioDeContacto(telefono, TipoMedio.TELEFONO, false));
        }

        if ("HUMANA".equalsIgnoreCase(tipoPersona)) {

            String nombre = "";
            String apellido = "";

            if (!nombreOrazonSocial.isEmpty()) {
                String[] partes = nombreOrazonSocial.split(" ", 2);
                nombre = partes[0].trim();
                apellido = partes.length > 1 ? partes[1].trim() : "";
            }

            return new DonanteHumano(
                    listaContactos, tipoDoc, documento, nombre, apellido, null, null, null);

        } else if ("JURIDICA".equalsIgnoreCase(tipoPersona)) {

            List<MedioDeContacto> mediosRep = new ArrayList<>();
            mediosRep.add(new MedioDeContacto(emailStr, TipoMedio.EMAIL, true));
            if (telefono != null && !telefono.isBlank()) {
                mediosRep.add(new MedioDeContacto(telefono, TipoMedio.TELEFONO, false));
            }
            Representante representante = new Representante(mediosRep);
            List<Representante> listaRepresentantes = new ArrayList<>();
            listaRepresentantes.add(representante);

            return new DonanteJuridico(
                    listaContactos,
                    tipoDoc,
                    documento,
                    nombreOrazonSocial,
                    null,
                    TipoJuridico.ONG,
                    listaRepresentantes);
        }

        throw new BusinessRuleException("Tipo de persona desconocido (debe ser HUMANA o JURIDICA)");
    }
}
