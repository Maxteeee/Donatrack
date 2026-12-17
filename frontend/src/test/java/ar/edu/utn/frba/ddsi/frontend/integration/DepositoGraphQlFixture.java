package ar.edu.utn.frba.ddsi.frontend.integration;

import java.util.stream.Collectors;
import java.util.stream.LongStream;

/** Respuestas de un backend simulado, sin depender de los records del cliente. */
public final class DepositoGraphQlFixture {
    private DepositoGraphQlFixture() {}

    public static String fila(long id, String estado) {
        return """
                {"id":"%d","estado":"%s","articulo":"Arroz","nombreDonante":"Ana Pérez",
                 "fechaRegistro":"2026-11-20","destacada":false,
                 "datosBienes":{"cantidad":3.75,"fechaVencimiento":null},"entidadAsignada":null}
                """
                .formatted(id, estado);
    }

    public static String pagina(String items, boolean siguiente, String cursor) {
        return """
                {"data":{"donacionesParaGestion":{"items":[%s],"haySiguiente":%s,"siguienteCursor":%s}}}
                """
                .formatted(items, siguiente, cursor == null ? "null" : "\"" + cursor + "\"");
    }

    public static String veinte(long inicio, String estado) {
        return pagina(
                LongStream.range(inicio, inicio + 20)
                        .mapToObj(id -> fila(id, estado))
                        .collect(Collectors.joining(",")),
                true,
                Long.toString(inicio + 19));
    }
}
