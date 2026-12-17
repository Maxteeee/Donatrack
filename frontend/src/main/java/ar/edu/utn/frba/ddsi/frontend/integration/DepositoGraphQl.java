package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDepositoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.PaginaDonacionesDepositoDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Contrato de lectura de la tabla; los valores del formulario nunca forman parte del documento. */
public final class DepositoGraphQl {
    private static final int LIMITE = 20;
    private static final Map<String, String> ESTADOS =
            Map.of(
                    "Deposito",
                    "DEPOSITO",
                    "Asignada",
                    "ASIGNADA",
                    "ListaParaEntregar",
                    "LISTA_PARA_ENTREGAR",
                    "EnTraslado",
                    "EN_TRASLADO",
                    "Entregada",
                    "ENTREGADA",
                    "EntregaFallida",
                    "ENTREGA_FALLIDA",
                    "Vencida",
                    "VENCIDA");
    static final String DOCUMENTO =
            """
            query DepositoTabla($filtro: FiltroDonacionesGestion, $limite: Int! = 20, $despuesDe: ID) {
              donacionesParaGestion(filtro: $filtro, limite: $limite, despuesDe: $despuesDe) {
                items {
                  id estado articulo nombreDonante fechaRegistro destacada
                  datosBienes { cantidad fechaVencimiento }
                  entidadAsignada { id razonSocial }
                }
                haySiguiente
                siguienteCursor
              }
            }
            """;

    private DepositoGraphQl() {}

    public static String normalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) return null;
        return ESTADOS.keySet().stream()
                .filter(e -> e.equalsIgnoreCase(estado))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Estado de donación desconocido"));
    }

    public static void validarCursor(String cursor) {
        if (cursor != null) id(cursor);
    }

    static PaginaDonacionesDepositoDTO consultar(
            RestClient cliente, String estado, LocalDate vencimiento, String cursor) {
        String normalizado = normalizarEstado(estado);
        validarCursor(cursor);
        var filtro =
                normalizado == null && vencimiento == null
                        ? null
                        : new Filtro(
                                normalizado == null ? null : ESTADOS.get(normalizado),
                                vencimiento == null ? null : vencimiento.toString());
        Respuesta respuesta;
        try {
            respuesta =
                    cliente.post()
                            .uri("/graphql")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(
                                    MediaType.parseMediaType("application/graphql-response+json"),
                                    MediaType.APPLICATION_JSON)
                            .body(
                                    new Solicitud(
                                            DOCUMENTO,
                                            "DepositoTabla",
                                            new Variables(filtro, LIMITE, cursor)))
                            .retrieve()
                            .body(Respuesta.class);
        } catch (RestClientResponseException | ResourceAccessException ex) {
            throw ex;
        } catch (RestClientException ex) {
            // No conservar cuerpos remotos en la excepción que maneja MVC.
            throw new LecturaDepositoException();
        }
        try {
            return validar(respuesta, cursor);
        } catch (IllegalArgumentException ex) {
            throw new LecturaDepositoException();
        }
    }

    private static PaginaDonacionesDepositoDTO validar(Respuesta respuesta, String cursor) {
        exigir(respuesta != null && (respuesta.errors() == null || respuesta.errors().isEmpty()));
        exigir(respuesta.data() != null && respuesta.data().donacionesParaGestion() != null);
        var pagina = respuesta.data().donacionesParaGestion();
        exigir(
                pagina.items() != null
                        && pagina.items().size() <= LIMITE
                        && pagina.haySiguiente() != null);
        long anterior = cursor == null ? 0 : id(cursor);
        for (var fila : pagina.items()) {
            exigir(fila != null && id(fila.id()) > anterior);
            anterior = id(fila.id());
        }
        if (pagina.haySiguiente()) {
            exigir(pagina.items().size() == LIMITE && id(pagina.siguienteCursor()) == anterior);
        } else {
            exigir(pagina.siguienteCursor() == null);
        }
        return new PaginaDonacionesDepositoDTO(
                pagina.items().stream().map(DepositoGraphQl::convertir).toList(),
                pagina.haySiguiente(),
                pagina.siguienteCursor());
    }

    private static DonacionDepositoDTO convertir(Fila fila) {
        String estado =
                ESTADOS.entrySet().stream()
                        .filter(e -> e.getValue().equals(fila.estado()))
                        .map(Map.Entry::getKey)
                        .findFirst()
                        .orElseThrow(IllegalArgumentException::new);
        exigir(fila.articulo() != null && fila.destacada() != null && fila.datosBienes() != null);
        var bienes = fila.datosBienes();
        exigir(bienes.cantidad() == null || Double.isFinite(bienes.cantidad()));
        var entidad = fila.entidadAsignada();
        if (entidad != null) exigir(entidad.razonSocial() != null);
        return new DonacionDepositoDTO(
                id(fila.id()),
                fila.nombreDonante() == null ? "Donante no disponible" : fila.nombreDonante(),
                fila.articulo(),
                bienes.cantidad(),
                fecha(bienes.fechaVencimiento(), true),
                estado,
                entidad == null ? null : id(entidad.id()),
                entidad == null ? null : entidad.razonSocial(),
                List.of(),
                Map.of(),
                fila.destacada(),
                fecha(fila.fechaRegistro(), false));
    }

    private static long id(String valor) {
        if (valor == null || !valor.matches("[0-9]+"))
            throw new IllegalArgumentException("ID inválido");
        long id = Long.parseLong(valor);
        if (id <= 0) throw new IllegalArgumentException("ID inválido");
        return id;
    }

    private static LocalDate fecha(String valor, boolean nullable) {
        if (valor == null && nullable) return null;
        exigir(valor != null && valor.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}"));
        try {
            return LocalDate.parse(valor);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Fecha inválida");
        }
    }

    private static void exigir(boolean condicion) {
        if (!condicion) throw new IllegalArgumentException("Página inválida");
    }

    record Solicitud(String query, String operationName, Variables variables) {}

    record Variables(Filtro filtro, int limite, String despuesDe) {}

    record Filtro(String estado, String fechaVencimiento) {}

    record Respuesta(Data data, List<Error> errors) {}

    record Error(
            String message,
            List<Ubicacion> locations,
            List<Object> path,
            Map<String, Object> extensions) {}

    record Ubicacion(Integer line, Integer column) {}

    record Data(Pagina donacionesParaGestion) {}

    record Pagina(
            @JsonProperty(required = true) List<Fila> items,
            @JsonProperty(required = true) Boolean haySiguiente,
            @JsonProperty(required = true) String siguienteCursor) {}

    record Fila(
            @JsonProperty(required = true) String id,
            @JsonProperty(required = true) String estado,
            @JsonProperty(required = true) String articulo,
            @JsonProperty(required = true) String nombreDonante,
            @JsonProperty(required = true) String fechaRegistro,
            @JsonProperty(required = true) Boolean destacada,
            @JsonProperty(required = true) Bienes datosBienes,
            @JsonProperty(required = true) Entidad entidadAsignada) {}

    record Bienes(
            @JsonProperty(required = true) Double cantidad,
            @JsonProperty(required = true) String fechaVencimiento) {}

    record Entidad(
            @JsonProperty(required = true) String id,
            @JsonProperty(required = true) String razonSocial) {}
}
