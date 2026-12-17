package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteHumanoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AdminRepresentanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.AsignacionDepositoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.BienFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CandidatoAsignacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDepositoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDestacadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionRecienteDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EstadisticasDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MapaEntregasDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.PaginaDonacionesDepositoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonacionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RepresentanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.net.http.HttpClient;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

/**
 * Cliente de integración contra el servicio de donaciones del backend.
 *
 * <p>Usa RestClient para comunicarse con el microservicio de donaciones. El resto del frontend
 * (controllers, vistas) solo conoce DTOs internos, así que cuando se integre el backend real el
 * cambio queda contenido acá adentro.
 */
@Component
public class DonacionesRestClient {

    public List<MapaEntregasDTO.Donacion> obtenerDetallesMapa(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        var respuesta =
                donacionesClient
                        .post()
                        .uri("/donaciones-segmentadas/detalles-mapa")
                        .header(HEADER_TOKEN_INTERNO, internalToken)
                        .body(ids)
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<MapaEntregasDTO.Donacion>>() {});
        if (respuesta == null)
            throw new RestClientException("Respuesta vacía de detalles del mapa");
        return respuesta;
    }

    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final String HEADER_TOKEN_INTERNO = "X-Internal-Token";
    private static final Duration TIMEOUT_IMPORTACION = Duration.ofSeconds(30);

    private final RestClient donacionesClient;
    private final String internalToken;

    @Autowired
    public DonacionesRestClient(
            @Qualifier("donacionesBackendRestClient") RestClient donacionesClient,
            @Value("${app.auth.internal-token:}") String internalToken) {
        this.donacionesClient = donacionesClient;
        this.internalToken = internalToken;
    }

    DonacionesRestClient(RestClient.Builder builder, String donacionesUrl) {
        this(builder.baseUrl(donacionesUrl).build(), "");
    }

    DonacionesRestClient(RestClient.Builder builder, String donacionesUrl, String internalToken) {
        this(builder.baseUrl(donacionesUrl).build(), internalToken);
    }

    /**
     * Alta de donante humano desde el panel de administrador. Vincula la cuenta ya creada en
     * autenticación ({@code usuarioAuthId}), que donaciones activa recién al persistir el perfil.
     * Si la llamada falla, el controlador revierte la cuenta en autenticación.
     */
    public void crearDonanteHumano(AdminDonanteHumanoFormDTO form, Long usuarioAuthId) {
        crearDonante(
                "/donantes/humanos",
                new DonanteHumanoRequest(
                        form.getTipoDocumento(),
                        form.getDocumento(),
                        form.getNombre(),
                        form.getApellido(),
                        form.getFechaNacimiento().toString(),
                        form.getGenero(),
                        medios(form.getEmail(), form.getTelefono()),
                        new DireccionRequest(
                                form.getCalle(),
                                form.getAltura(),
                                form.getCiudad(),
                                form.getProvincia()),
                        usuarioAuthId));
    }

    /**
     * Alta de donante jurídico desde el panel de administrador. La cuenta de autenticación se creó
     * con el correo de un representante ({@code emailRepresentante}), así que el usuarioAuthId se
     * vincula a ese representante (o al primero si ninguno coincide).
     */
    public void crearDonanteJuridico(
            AdminDonanteJuridicoFormDTO form, String emailRepresentante, Long usuarioAuthId) {
        List<RepresentanteRequest> representantes =
                representantesDeAdmin(form.getRepresentantes(), emailRepresentante, usuarioAuthId);

        crearDonante(
                "/donantes/juridicos",
                new DonanteJuridicoRequest(
                        form.getTipoDocumento(),
                        form.getDocumento(),
                        form.getRazonSocial(),
                        (form.getRubro() == null || form.getRubro().isBlank())
                                ? null
                                : form.getRubro().trim(),
                        form.getTipoJuridico(),
                        medios(form.getEmail(), form.getTelefono()),
                        representantes,
                        new DireccionRequest(
                                form.getCalle(),
                                form.getAltura(),
                                form.getCiudad(),
                                form.getProvincia())));
    }

    public ResultadoImportacionDonantes importarDonantesCsv(MultipartFile archivo) {
        MultiValueMap<String, Object> cuerpo = new LinkedMultiValueMap<>();
        cuerpo.add("archivo", archivo.getResource());

        var factory =
                new JdkClientHttpRequestFactory(
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        factory.setReadTimeout(TIMEOUT_IMPORTACION);

        ResultadoImportacionDonantes resultado =
                donacionesClient
                        .mutate()
                        .requestFactory(factory)
                        .build()
                        .post()
                        .uri("/donantes/importar-csv")
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .body(cuerpo)
                        .retrieve()
                        .body(ResultadoImportacionDonantes.class);
        if (resultado == null || resultado.importacionId() == null)
            throw new RestClientException(
                    "Donaciones no devolvió el identificador de la importación");
        return resultado;
    }

    /**
     * Alta de donante humano durante el registro público. Vincula la cuenta ya creada en
     * autenticación (usuarioAuthId), que donaciones activa recién al persistir el perfil. Si la
     * llamada falla, el registro revierte la cuenta en autenticación.
     */
    public void crearDonanteHumanoDesdeRegistro(RegistroDonanteFormDTO form, Long usuarioAuthId) {
        crearDonanteDeRegistro(
                "/donantes/humanos",
                new DonanteHumanoRequest(
                        form.getTipoDocumento(),
                        form.getNumeroDocumento(),
                        form.getNombre(),
                        form.getApellido(),
                        form.getFechaNacimiento().toString(),
                        form.getGenero(),
                        medios(form.getEmail(), form.getTelefono()),
                        new DireccionRequest(
                                form.getCalle(),
                                form.getAltura(),
                                form.getCiudad(),
                                form.getProvincia()),
                        usuarioAuthId));
    }

    /**
     * Alta de donante jurídico durante el registro público. La cuenta de autenticación se creó con
     * el correo de un representante ({@code emailRepresentante}), así que el usuarioAuthId se
     * vincula a ese representante (o al primero si ninguno coincide).
     */
    public void crearDonanteJuridicoDesdeRegistro(
            RegistroDonanteJuridicoFormDTO form, String emailRepresentante, Long usuarioAuthId) {
        List<RepresentanteRequest> representantes =
                representantesDeRegistro(
                        form.getRepresentantes(), emailRepresentante, usuarioAuthId);

        crearDonanteDeRegistro(
                "/donantes/juridicos",
                new DonanteJuridicoRequest(
                        form.getTipoDocumento(),
                        form.getNumeroDocumento(),
                        form.getRazonSocial(),
                        (form.getRubro() == null || form.getRubro().isBlank())
                                ? null
                                : form.getRubro().trim(),
                        form.getTipoJuridico(),
                        medios(form.getEmail(), form.getTelefono()),
                        representantes,
                        new DireccionRequest(
                                form.getCalle(),
                                form.getAltura(),
                                form.getCiudad(),
                                form.getProvincia())));
    }

    /**
     * Resuelve el id del perfil de donante de un usuario de autenticación: el id de la cuenta no es
     * el id del donante. Devuelve vacío si el usuario todavía no tiene perfil de donante.
     */
    public Optional<Long> obtenerIdDonantePorUsuarioAuth(Long usuarioAuthId) {
        try {
            DonantePorUsuarioResponse respuesta =
                    donacionesClient
                            .get()
                            .uri("/donantes/por-usuario-auth/{usuarioAuthId}", usuarioAuthId)
                            .retrieve()
                            .body(DonantePorUsuarioResponse.class);
            // Humano y jurídico exponen el id dentro de los atributos base.
            return Optional.ofNullable(respuesta)
                    .map(DonantePorUsuarioResponse::atributosBase)
                    .map(DonantePorUsuarioResponse.DonanteBaseResponse::id);
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    private List<RepresentanteRequest> representantesDeRegistro(
            List<RepresentanteFormDTO> representantes,
            String emailRepresentante,
            Long usuarioAuthId) {
        int indiceDeLaCuenta =
                indiceDeRepresentante(representantes, rep -> rep.getEmail(), emailRepresentante);

        List<RepresentanteRequest> requests = new ArrayList<>();
        for (int i = 0; i < representantes.size(); i++) {
            RepresentanteFormDTO representante = representantes.get(i);
            requests.add(
                    new RepresentanteRequest(
                            mediosDeRepresentante(
                                    representante.getEmail(), representante.getTelefono()),
                            i == indiceDeLaCuenta ? usuarioAuthId : null));
        }
        return requests;
    }

    /**
     * Igual que {@link #representantesDeRegistro(List, String, Long)} pero para los representantes
     * del formulario de administración, que son de otro tipo y por eso no se puede sobrecargar el
     * método (compartirían la misma erasure).
     */
    private List<RepresentanteRequest> representantesDeAdmin(
            List<AdminRepresentanteFormDTO> representantes,
            String emailRepresentante,
            Long usuarioAuthId) {
        int indiceDeLaCuenta =
                indiceDeRepresentante(representantes, rep -> rep.getEmail(), emailRepresentante);

        List<RepresentanteRequest> requests = new ArrayList<>();
        for (int i = 0; i < representantes.size(); i++) {
            AdminRepresentanteFormDTO representante = representantes.get(i);
            requests.add(
                    new RepresentanteRequest(
                            mediosDeRepresentante(
                                    representante.getEmail(), representante.getTelefono()),
                            i == indiceDeLaCuenta ? usuarioAuthId : null));
        }
        return requests;
    }

    /** Posición del representante al que pertenece la cuenta; el primero si ninguno coincide. */
    private <T> int indiceDeRepresentante(
            List<T> representantes, Function<T, String> emailDe, String emailRepresentante) {
        for (int i = 0; i < representantes.size(); i++) {
            if (esMismoEmail(emailDe.apply(representantes.get(i)), emailRepresentante)) {
                return i;
            }
        }
        return 0;
    }

    private boolean esMismoEmail(String emailDelRepresentante, String emailBuscado) {
        return emailDelRepresentante != null
                && emailBuscado != null
                && emailBuscado.trim().equalsIgnoreCase(emailDelRepresentante.trim());
    }

    // Igual que `medios`, pero sin exigir correo: un representante puede tener solo teléfono.
    private List<MedioContactoRequest> mediosDeRepresentante(String email, String telefono) {
        List<MedioContactoRequest> medios = new ArrayList<>();
        boolean hayEmail = email != null && !email.isBlank();
        if (hayEmail) {
            medios.add(new MedioContactoRequest("EMAIL", email.trim(), true));
        }
        if (telefono != null && !telefono.isBlank()) {
            medios.add(new MedioContactoRequest("TELEFONO", telefono.trim(), !hayEmail));
        }
        return medios;
    }

    public List<DonanteResumen> buscarDonantes(String texto) {
        return donacionesClient
                .get()
                .uri(uri -> uri.path("/donantes").queryParam("buscar", texto).build())
                .retrieve()
                .body(new ParameterizedTypeReference<List<DonanteResumen>>() {});
    }

    public List<SubcategoriaDTO> obtenerSubcategorias() {
        return Objects.requireNonNull(
                        donacionesClient
                                .get()
                                .uri("/subcategorias?size=200")
                                .retrieve()
                                .body(PaginaSubcategorias.class))
                .content();
    }

    /*
     * Alta y edición del catálogo de categorías y subcategorías. Son endpoints de escritura del
     * microservicio, así que solo los acepta el rol ADMINISTRADOR: el panel es la única vía por la
     * que el catálogo cambia, y el servicio rechaza al resto con 403.
     */

    public List<CategoriaDTO> obtenerCategorias() {
        return Objects.requireNonNull(
                        donacionesClient
                                .get()
                                .uri("/categorias?size=200")
                                .retrieve()
                                .body(PaginaCategorias.class))
                .content();
    }

    public void crearCategoria(String nombre) {
        donacionesClient
                .post()
                .uri("/categorias")
                .body(new CategoriaRequest(nombre))
                .retrieve()
                .toBodilessEntity();
    }

    public void actualizarCategoria(Long id, String nombre) {
        donacionesClient
                .put()
                .uri("/categorias/{id}", id)
                .body(new CategoriaRequest(nombre))
                .retrieve()
                .toBodilessEntity();
    }

    public void crearSubcategoria(SubcategoriaFormDTO form) {
        donacionesClient
                .post()
                .uri("/subcategorias")
                .body(
                        new SubcategoriaRequest(
                                form.getNombre(),
                                form.getCategoriaId(),
                                form.getTipo(),
                                form.getUnidad()))
                .retrieve()
                .toBodilessEntity();
    }

    public void actualizarSubcategoria(Long id, SubcategoriaFormDTO form) {
        donacionesClient
                .put()
                .uri("/subcategorias/{id}", id)
                .body(
                        new SubcategoriaActualizacionRequest(
                                form.getNombre(), form.getTipo(), form.getUnidad()))
                .retrieve()
                .toBodilessEntity();
    }

    public void crearDonacion(RegistroDonacionFormDTO form, List<SubcategoriaDTO> subcategorias) {
        Map<Long, String> tipoPorSubcategoria = new HashMap<>();
        subcategorias.forEach(s -> tipoPorSubcategoria.put(s.id(), s.tipo()));

        List<BienRequest> bienes =
                form.getBienes().stream()
                        .map(bien -> crearBienRequest(bien, tipoPorSubcategoria))
                        .toList();

        donacionesClient
                .post()
                .uri("/donaciones")
                .body(new DonacionRequest(form.getDonanteId(), form.getDescripcion(), bienes))
                .retrieve()
                .toBodilessEntity();
    }

    private BienRequest crearBienRequest(BienFormDTO bien, Map<Long, String> tipoPorSubcategoria) {
        String tipo = tipoPorSubcategoria.get(bien.getSubCategoriaId());
        Boolean usado = "CON_ESTADO".equals(tipo) ? Boolean.TRUE.equals(bien.getUsado()) : null;
        String vencimiento =
                ("PERECEDERO".equals(tipo) && bien.getFechaVencimiento() != null)
                        ? bien.getFechaVencimiento().toString()
                        : null;
        String foto =
                (bien.getFoto() == null || bien.getFoto().isBlank()) ? null : bien.getFoto().trim();

        return new BienRequest(
                bien.getNombre(),
                bien.getDescripcion(),
                bien.getCantidad(),
                bien.getSubCategoriaId(),
                usado,
                vencimiento,
                foto,
                bien.getPesoKg(),
                bien.getVolumenM3());
    }

    private void crearDonante(String uri, Object request) {
        donacionesClient.post().uri(uri).body(request).retrieve().toBodilessEntity();
    }

    // Las altas del registro público viajan con el token interno: el usuario todavía no tiene JWT
    // (su cuenta recién se creó y sigue pendiente de activación) y el endpoint no es anónimo.
    private void crearDonanteDeRegistro(String uri, Object request) {
        donacionesClient
                .post()
                .uri(uri)
                .header(HEADER_TOKEN_INTERNO, internalToken)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    private List<MedioContactoRequest> medios(String email, String telefono) {
        List<MedioContactoRequest> medios = new ArrayList<>();
        medios.add(new MedioContactoRequest("EMAIL", email, true));
        if (telefono != null && !telefono.isBlank()) {
            medios.add(new MedioContactoRequest("TELEFONO", telefono, false));
        }
        return medios;
    }

    public List<DonacionDTO> obtenerDonacionesPorDonante(Long donanteId) {
        DonacionDonanteResponse[] respuesta =
                donacionesClient
                        .get()
                        .uri("/donantes/{donanteId}/donaciones", donanteId)
                        .retrieve()
                        .body(DonacionDonanteResponse[].class);
        if (respuesta == null) {
            return List.of();
        }
        return java.util.Arrays.stream(respuesta)
                .map(
                        donacion ->
                                new DonacionDTO(
                                        donacion.id(),
                                        donacion.descripcion(),
                                        donacion.categoria(),
                                        EstadoDonacion.desdeBackend(donacion.estado()),
                                        donacion.entidadDestino() == null
                                                ? "Sin asignar"
                                                : donacion.entidadDestino(),
                                        donacion.fecha(),
                                        donacion.subCategoria(),
                                        donacion.bienes() == null
                                                ? List.of()
                                                : donacion.bienes().stream()
                                                        .map(
                                                                bien ->
                                                                        new DonacionDTO
                                                                                .BienDonacionDTO(
                                                                                bien.nombre(),
                                                                                bien.cantidad(),
                                                                                bien.unidad(),
                                                                                bien.descripcion(),
                                                                                bien.foto()))
                                                        .toList(),
                                        List.of()))
                .toList();
    }

    private record DonacionDonanteResponse(
            Long id,
            String descripcion,
            String categoria,
            String estado,
            String entidadDestino,
            LocalDate fecha,
            String subCategoria,
            List<BienDonanteResponse> bienes) {}

    private record BienDonanteResponse(
            String nombre, Double cantidad, String unidad, String descripcion, String foto) {}

    public EstadisticasDTO obtenerEstadisticas() {
        EstadisticasResponse estadisticas =
                donacionesClient
                        .get()
                        .uri("/estadisticas")
                        .retrieve()
                        .body(EstadisticasResponse.class);
        if (estadisticas == null) {
            throw new RestClientException("Respuesta vacía del servicio de donaciones");
        }
        return new EstadisticasDTO(estadisticas.totalDonaciones(), estadisticas.totalEntidades());
    }

    public List<DonacionRecienteDTO> obtenerDonacionesRecientes() {
        DonacionRecienteResponse[] respuesta =
                donacionesClient
                        .get()
                        .uri("/donaciones/recientes?limite=10")
                        .retrieve()
                        .body(DonacionRecienteResponse[].class);
        if (respuesta == null) {
            throw new RestClientException("Respuesta vacía del servicio de donaciones");
        }
        return Arrays.stream(respuesta)
                .map(
                        r ->
                                new DonacionRecienteDTO(
                                        r.titulo(),
                                        r.categoria(),
                                        r.entidad() == null ? "Sin asignar" : r.entidad(),
                                        r.fecha().format(FORMATO_FECHA)))
                .toList();
    }

    public List<DonacionDestacadaDTO> obtenerDonacionesDestacadas() {
        DonacionDestacadaResponse[] respuesta =
                donacionesClient
                        .get()
                        .uri("/donaciones/destacadas")
                        .retrieve()
                        .body(DonacionDestacadaResponse[].class);
        if (respuesta == null) {
            throw new RestClientException("Respuesta vacía del servicio de donaciones");
        }
        return Arrays.stream(respuesta)
                .map(
                        r ->
                                new DonacionDestacadaDTO(
                                        r.titulo(),
                                        r.categoria(),
                                        r.entidad() == null ? "Sin asignar" : r.entidad(),
                                        r.fecha().format(FORMATO_FECHA)))
                .toList();
    }

    public PaginaDonacionesDepositoDTO obtenerDonacionesEnDeposito(
            String estado, LocalDate fechaVencimiento, String despuesDe) {
        var pagina =
                DepositoGraphQl.consultar(donacionesClient, estado, fechaVencimiento, despuesDe);
        var donaciones = pagina.items();

        // Las candidatas solo hacen falta si hay donaciones cuya entidad todavía se puede elegir o
        // cambiar
        Map<Long, PropuestaResponse> propuestas =
                donaciones.stream()
                                .anyMatch(
                                        d ->
                                                "Deposito".equals(d.estado())
                                                        || "Asignada".equals(d.estado()))
                        ? propuestasPorDonacion()
                        : Map.of();

        var items =
                donaciones.stream()
                        .map(
                                d -> {
                                    PropuestaResponse p = propuestas.get(d.id());
                                    return new DonacionDepositoDTO(
                                            d.id(),
                                            d.donante(),
                                            d.articulo(),
                                            d.cantidad(),
                                            d.vencimiento(),
                                            d.estado(),
                                            d.entidadAsignadaId(),
                                            d.entidadAsignada(),
                                            p == null ? List.of() : coincidencias(p),
                                            p == null ? Map.of() : rankings(p),
                                            d.esDestacada(),
                                            d.fecha());
                                })
                        .toList();
        return new PaginaDonacionesDepositoDTO(
                items, pagina.haySiguiente(), pagina.siguienteCursor());
    }

    public void actualizarDestacada(Long id, boolean esDestacada) {
        donacionesClient
                .patch()
                .uri("/donaciones-segmentadas/{id}/destacada", id)
                .body(Map.of("esDestacada", esDestacada))
                .retrieve()
                .toBodilessEntity();
    }

    public void asignarDonacion(Long donacionId, AsignacionDepositoFormDTO form) {
        cambiarEstado(
                donacionId,
                new CambioEstadoRequest(
                        "ASIGNAR",
                        "Asignación desde gestión de depósito",
                        form.necesidadId(),
                        form.entidadId()));
    }

    public void marcarComoVencida(Long donacionId) {
        cambiarEstado(
                donacionId,
                new CambioEstadoRequest(
                        "VENCER",
                        "Marcada como vencida por el administrador del depósito",
                        null,
                        null));
    }

    public void restaurarDonacion(Long donacionId) {
        cambiarEstado(
                donacionId,
                new CambioEstadoRequest(
                        "RESTAURAR", "Restaurada por el administrador del depósito", null, null));
    }

    private void cambiarEstado(Long donacionId, CambioEstadoRequest request) {
        donacionesClient
                .patch()
                .uri("/donaciones-segmentadas/{id}/estado", donacionId)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    private Map<Long, PropuestaResponse> propuestasPorDonacion() {
        List<PropuestaResponse> propuestas =
                donacionesClient
                        .get()
                        .uri("/propuestas")
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});

        Map<Long, PropuestaResponse> resultado = new HashMap<>();
        if (propuestas == null) throw new RestClientException("Respuesta vacía de propuestas");
        propuestas.forEach(
                p -> {
                    if (p == null
                            || p.donacionSegmentadaId() == null
                            || p.rankings() == null
                            || p.coincidenciasIds() == null)
                        throw new RestClientException("Respuesta inválida de propuestas");
                    resultado.put(p.donacionSegmentadaId(), p);
                });
        return resultado;
    }

    // Entidades que aparecen en el top de ambos algoritmos, de mayor a menor puntaje total
    private List<CandidatoAsignacionDTO> coincidencias(PropuestaResponse p) {
        Map<Long, String> nombres = new HashMap<>();
        p.rankings()
                .forEach(
                        r ->
                                r.entradas()
                                        .forEach(
                                                e ->
                                                        nombres.put(
                                                                e.entidad().id(),
                                                                e.entidad().razonSocial())));
        return p.coincidenciasIds().stream()
                .sorted(Comparator.comparingDouble(CoincidenciaResponse::puntaje).reversed())
                .map(
                        c ->
                                new CandidatoAsignacionDTO(
                                        c.entidadId(), c.necesidadId(), nombres.get(c.entidadId())))
                .toList();
    }

    // Top de cada algoritmo por separado, en el orden de su ranking (se muestra si no hay
    // coincidencias)
    private Map<String, List<CandidatoAsignacionDTO>> rankings(PropuestaResponse p) {
        Map<String, List<CandidatoAsignacionDTO>> resultado = new LinkedHashMap<>();
        p.rankings().stream()
                .filter(r -> !r.entradas().isEmpty())
                .forEach(
                        r ->
                                resultado.put(
                                        r.algoritmo(),
                                        r.entradas().stream()
                                                .map(
                                                        e ->
                                                                new CandidatoAsignacionDTO(
                                                                        e.entidad().id(),
                                                                        e.necesidadId(),
                                                                        e.entidad().razonSocial()))
                                                .toList()));
        return resultado;
    }

    // Records de los formatos de datos enviados y recibidos x donaciones-service
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record DonanteHumanoRequest(
            String tipoDocumento,
            String documento,
            String nombre,
            String apellido,
            String fechaNacimiento,
            String genero,
            List<MedioContactoRequest> mediosDeContacto,
            DireccionRequest direccion,
            Long usuarioAuthId) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record DonanteJuridicoRequest(
            String tipoDocumento,
            String documento,
            String razonSocial,
            String rubro,
            String tipoJuridico,
            List<MedioContactoRequest> mediosDeContacto,
            List<RepresentanteRequest> representantes,
            DireccionRequest direccion) {}

    public record DonanteResumen(Long id, String nombre, String tipoDocumento, String documento) {}

    public record ResultadoImportacionDonantes(UUID importacionId, String estado) {}

    public record ImportacionResumen(
            UUID id,
            String nombre,
            String estado,
            java.time.Instant creadaEn,
            java.time.Instant finalizadaEn,
            boolean lecturaTerminada,
            long ultimoRegistro,
            long completos,
            long errores,
            long duplicados,
            long pendientes,
            String errorGeneral) {
        public boolean activa() {
            return "PENDIENTE".equals(estado) || "EN_PROCESO".equals(estado);
        }

        public String etiquetaEstado() {
            return switch (estado) {
                case "PENDIENTE" -> "Pendiente";
                case "EN_PROCESO" -> "En proceso";
                case "FINALIZADA" -> "Finalizada";
                case "FINALIZADA_CON_ERRORES" -> "Finalizada con errores";
                case "FALLIDA" -> "Fallida";
                default -> estado;
            };
        }
    }

    public record HistorialImportaciones(
            List<ImportacionResumen> contenido, int pagina, int totalPaginas, long totalElementos) {
        public boolean activa() {
            return contenido.stream().anyMatch(ImportacionResumen::activa);
        }
    }

    public HistorialImportaciones listarImportaciones(int pagina) {
        return donacionesClient
                .get()
                .uri("/importaciones?page={page}&size=20", Math.max(0, pagina))
                .retrieve()
                .body(HistorialImportaciones.class);
    }

    public ImportacionResumen obtenerImportacion(UUID id) {
        return donacionesClient
                .get()
                .uri("/importaciones/{id}", id)
                .retrieve()
                .body(ImportacionResumen.class);
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record RepresentanteRequest(List<MedioContactoRequest> mediosDeContacto, Long usuarioAuthId) {}

    record MedioContactoRequest(String tipo, String valor, boolean esDefault) {}

    record DireccionRequest(String calle, String altura, String ciudad, String provincia) {}

    // Respuesta de /donantes/por-usuario-auth: el id viaja dentro de los atributos base, tanto en
    // humano como en jurídico.
    record DonantePorUsuarioResponse(DonanteBaseResponse atributosBase) {
        record DonanteBaseResponse(Long id) {}
    }

    @JsonInclude(
            JsonInclude.Include
                    .NON_NULL) // los campos que no corresponden al tipo de subcategoría se omiten
    record BienRequest(
            String nombre,
            String descripcion,
            Double cantidad,
            Long subCategoriaId,
            Boolean usado,
            String fechaVencimiento,
            String foto,
            Double pesoKg,
            Double volumenM3) {}

    record DonacionRequest(Long donanteId, String descripcion, List<BienRequest> bienes) {}

    record PaginaSubcategorias(List<SubcategoriaDTO> content) {}

    record PaginaCategorias(List<CategoriaDTO> content) {}

    record CategoriaRequest(String nombre) {}

    record SubcategoriaRequest(String nombre, Long categoriaId, String tipo, String unidad) {}

    record SubcategoriaActualizacionRequest(String nombre, String tipo, String unidad) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record CambioEstadoRequest(String evento, String motivo, Long necesidadId, Long entidadId) {}

    record PropuestaResponse(
            Long donacionSegmentadaId,
            List<CoincidenciaResponse> coincidenciasIds,
            List<RankingResponse> rankings) {}

    record CoincidenciaResponse(Long entidadId, Long necesidadId, double puntaje) {}

    record RankingResponse(String algoritmo, List<EntradaRankingResponse> entradas) {}

    record EntradaRankingResponse(EntidadResumenResponse entidad, Long necesidadId) {}

    record EntidadResumenResponse(Long id, String razonSocial) {}

    record EstadisticasResponse(long totalDonaciones, long totalEntidades) {}

    record DonacionDestacadaResponse(
            Long id, String titulo, String categoria, String entidad, LocalDate fecha) {}

    record DonacionRecienteResponse(
            Long id, String titulo, String categoria, String entidad, LocalDate fecha) {}
}
