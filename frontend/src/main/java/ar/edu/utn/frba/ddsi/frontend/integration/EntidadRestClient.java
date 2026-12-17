package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.Cantidades;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.PaginaEventos;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.Segmento;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaOpcionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Cliente de integración contra el servicio de donaciones para el portal de la entidad
 * beneficiaria: sus necesidades, las donaciones que tiene asignadas y los traslados que van hacia
 * ella.
 */
@Component
public class EntidadRestClient {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final int MAXIMO_SUBCATEGORIAS = 500;

    private final RestClient donacionesClient;

    @Autowired
    public EntidadRestClient(
            @Qualifier("donacionesBackendRestClient") RestClient donacionesClient) {
        this.donacionesClient = donacionesClient;
    }

    EntidadRestClient(RestClient.Builder builder, String donacionesUrl) {
        this(builder.baseUrl(donacionesUrl).build());
    }

    // ── Necesidades ──

    public List<NecesidadDTO> obtenerNecesidades(Long entidadId) {
        try {
            NecesidadResponse[] respuesta =
                    donacionesClient
                            .get()
                            .uri("/entidades-beneficiarias/{id}/necesidades", entidadId)
                            .retrieve()
                            .body(NecesidadResponse[].class);
            if (respuesta == null) throw respuestaVacia();
            return Arrays.stream(respuesta)
                    .map(
                            n ->
                                    new NecesidadDTO(
                                            n.id(),
                                            n.categoria(),
                                            n.subcategoria(),
                                            Cantidades.unidad(n.unidad()),
                                            n.tipo(),
                                            n.descripcion(),
                                            n.cantidadSolicitada(),
                                            n.cantidadRecibida(),
                                            n.fechaCreacion() == null
                                                    ? ""
                                                    : FECHA.format(n.fechaCreacion()),
                                            n.satisfecha(),
                                            periodo(n.periodoTipo(), n.periodoCantidad()),
                                            n.cantidadAsignada(),
                                            n.cantidadObjetivoEtapa(),
                                            n.fechaInicioEtapa(),
                                            n.fechaFinEtapa()))
                    .toList();
        } catch (RestClientException ex) {
            throw errorDeLectura(ex, "No se pudieron consultar las necesidades");
        }
    }

    public void crearNecesidad(Long entidadId, NecesidadFormDTO form) {
        PeriodoRequest periodo =
                form.esRecurrente()
                        ? new PeriodoRequest(form.getPeriodoTipo(), form.getPeriodoCantidad())
                        : null;
        try {
            donacionesClient
                    .post()
                    .uri("/necesidades")
                    .body(
                            new CrearNecesidadRequest(
                                    entidadId,
                                    form.getTipo(),
                                    periodo,
                                    form.getDescripcion().trim(),
                                    form.getSubcategoriaId(),
                                    form.getCantidad().doubleValue()))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw errorDeEscritura(ex, "No se pudo registrar la necesidad");
        }
    }

    public void actualizarNecesidad(Long necesidadId, String descripcion, Double cantidad) {
        try {
            donacionesClient
                    .patch()
                    .uri("/necesidades/{id}", necesidadId)
                    .body(new ActualizarNecesidadRequest(descripcion.trim(), cantidad))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw errorDeEscritura(ex, "No se pudo actualizar la necesidad");
        }
    }

    public void eliminarNecesidad(Long necesidadId) {
        try {
            donacionesClient
                    .delete()
                    .uri("/necesidades/{id}", necesidadId)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException ex) {
            throw errorDeEscritura(ex, "No se pudo eliminar la necesidad");
        }
    }

    public List<SubcategoriaOpcionDTO> obtenerSubcategorias() {
        try {
            PaginaSubcategorias pagina =
                    donacionesClient
                            .get()
                            .uri(
                                    uri ->
                                            uri.path("/subcategorias")
                                                    .queryParam("size", MAXIMO_SUBCATEGORIAS)
                                                    .build())
                            .retrieve()
                            .body(PaginaSubcategorias.class);
            if (pagina == null || pagina.content() == null) throw respuestaVacia();
            return pagina.content().stream()
                    .map(
                            s ->
                                    new SubcategoriaOpcionDTO(
                                            s.id(),
                                            s.nombre(),
                                            s.categoriaNombre(),
                                            Cantidades.unidad(s.unidad())))
                    .sorted(
                            Comparator.comparing(SubcategoriaOpcionDTO::categoria)
                                    .thenComparing(SubcategoriaOpcionDTO::nombre))
                    .toList();
        } catch (RestClientException ex) {
            throw errorDeLectura(ex, "No se pudo consultar el catálogo de subcategorías");
        }
    }

    // ── Donaciones asignadas ──

    public List<DonacionAsignadaDTO> obtenerDonacionesAsignadas(Long entidadId) {
        try {
            DonacionResponse[] respuesta =
                    donacionesClient
                            .get()
                            .uri("/entidades-beneficiarias/{id}/donaciones", entidadId)
                            .retrieve()
                            .body(DonacionResponse[].class);
            if (respuesta == null) throw respuestaVacia();
            return Arrays.stream(respuesta)
                    .map(
                            d ->
                                    new DonacionAsignadaDTO(
                                            d.id(),
                                            d.subcategoria(),
                                            d.descripcion(),
                                            d.categoria(),
                                            EstadoDonacion.desdeBackend(d.estado()),
                                            d.donante(),
                                            Cantidades.formatear(d.cantidad())
                                                    + " "
                                                    + Cantidades.unidad(d.unidad()),
                                            d.fecha() == null ? "" : FECHA.format(d.fecha()),
                                            d.fechaAsignacion() == null
                                                    ? ""
                                                    : FECHA.format(d.fechaAsignacion()),
                                            null,
                                            null,
                                            0,
                                            List.of()))
                    .toList();
        } catch (RestClientException ex) {
            throw errorDeLectura(ex, "No se pudieron consultar las donaciones asignadas");
        }
    }

    // ── Seguimiento ──

    public List<Segmento> obtenerTraslados(Long entidadId) {
        Segmento[] respuesta =
                donacionesClient
                        .get()
                        .uri("/entidades-beneficiarias/{id}/seguimiento", entidadId)
                        .retrieve()
                        .body(Segmento[].class);
        if (respuesta == null)
            throw new RestClientException("Respuesta vacía de seguimiento de Donaciones");
        return Arrays.asList(respuesta);
    }

    public PaginaEventos obtenerEventos(Long entidadId, String cursor) {
        PaginaEventos pagina =
                donacionesClient
                        .get()
                        .uri(
                                builder -> {
                                    builder.path(
                                            "/entidades-beneficiarias/{id}/seguimiento/eventos");
                                    if (cursor != null && !cursor.isBlank())
                                        builder.queryParam("cursor", cursor);
                                    return builder.build(entidadId);
                                })
                        .retrieve()
                        .body(PaginaEventos.class);
        if (pagina == null) throw new RestClientException("Respuesta vacía del historial");
        return pagina;
    }

    // ── Errores ──

    private ResponseStatusException respuestaVacia() {
        return new ResponseStatusException(
                HttpStatus.BAD_GATEWAY, "Respuesta vacía del servicio de donaciones");
    }

    private ResponseStatusException errorDeLectura(RestClientException ex, String mensaje) {
        if (ex instanceof RestClientResponseException respuesta
                && respuesta.getStatusCode().value() == 404) {
            return new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Entidad beneficiaria no encontrada", ex);
        }
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, mensaje, ex);
    }

    /**
     * Un rechazo 4xx del backend es un problema del pedido: se conserva su mensaje para mostrárselo
     * a la entidad.
     */
    private ResponseStatusException errorDeEscritura(RestClientException ex, String mensaje) {
        if (ex instanceof RestClientResponseException respuesta
                && respuesta.getStatusCode().is4xxClientError()) {
            String detalle = null;
            try {
                ErrorBackend error = respuesta.getResponseBodyAs(ErrorBackend.class);
                detalle = error == null ? null : error.message();
            } catch (RuntimeException ignored) {
                // El cuerpo no tenía el formato de error esperado: alcanza con el mensaje genérico.
            }
            return new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    detalle == null || detalle.isBlank() ? mensaje : detalle,
                    ex);
        }
        return new ResponseStatusException(HttpStatus.BAD_GATEWAY, mensaje, ex);
    }

    private static String periodo(String tipo, Integer cantidad) {
        if (tipo == null || cantidad == null) return null;
        boolean uno = cantidad == 1;
        return switch (tipo) {
            case "DIA" -> uno ? "Cada día" : "Cada " + cantidad + " días";
            case "SEMANA" -> uno ? "Cada semana" : "Cada " + cantidad + " semanas";
            case "MES" -> uno ? "Cada mes" : "Cada " + cantidad + " meses";
            case "ANIO" -> uno ? "Cada año" : "Cada " + cantidad + " años";
            default -> null;
        };
    }

    private record NecesidadResponse(
            Long id,
            String categoria,
            String subcategoria,
            String unidad,
            String tipo,
            String descripcion,
            double cantidadSolicitada,
            double cantidadRecibida,
            LocalDate fechaCreacion,
            boolean satisfecha,
            String periodoTipo,
            Integer periodoCantidad,
            double cantidadAsignada,
            double cantidadObjetivoEtapa,
            LocalDate fechaInicioEtapa,
            LocalDate fechaFinEtapa) {}

    private record DonacionResponse(
            Long id,
            String descripcion,
            String categoria,
            String subcategoria,
            String estado,
            String donante,
            double cantidad,
            String unidad,
            LocalDate fecha,
            LocalDateTime fechaAsignacion) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record SubcategoriaResponse(
            Long id, String nombre, String categoriaNombre, String unidad) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaginaSubcategorias(List<SubcategoriaResponse> content) {}

    private record PeriodoRequest(String tipo, Integer cantidad) {}

    private record CrearNecesidadRequest(
            Long entidadBeneficiariaId,
            String tipo,
            PeriodoRequest periodoNecesidad,
            String descripcion,
            Long subcategoriaId,
            Double cantidadSolicitada) {}

    private record ActualizarNecesidadRequest(String descripcion, Double cantidadSolicitada) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ErrorBackend(String error, String message) {}
}
