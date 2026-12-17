package ar.edu.utn.frba.ddsi.frontend.services;

import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntregasEntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.GrupoDonacionesEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Donaciones asignadas a una entidad beneficiaria, combinadas con la entrega de Logística que las
 * transporta para poder confirmar su recepción y documentarla con fotos.
 */
@Service
public class DonacionesEntidadService {
    private static final Logger log = LoggerFactory.getLogger(DonacionesEntidadService.class);
    private static final String EN_TRASLADO = "EN_TRASLADO";
    private static final String ENTREGADA = "ENTREGADA";

    private final EntidadRestClient donaciones;
    private final EntregasEntidadRestClient entregas;
    private final AlmacenFotosEntrega almacenFotos;

    public DonacionesEntidadService(
            EntidadRestClient donaciones,
            EntregasEntidadRestClient entregas,
            AlmacenFotosEntrega almacenFotos) {
        this.donaciones = donaciones;
        this.entregas = entregas;
        this.almacenFotos = almacenFotos;
    }

    public record Listado(List<DonacionAsignadaDTO> donaciones, String aviso) {
        public List<GrupoDonacionesEntidadDTO> grupos() {
            List<List<DonacionAsignadaDTO>> ordenados = new ArrayList<>();
            Map<Long, List<DonacionAsignadaDTO>> porEntrega = new HashMap<>();
            for (DonacionAsignadaDTO donacion : donaciones) {
                List<DonacionAsignadaDTO> grupo =
                        donacion.entregaId() == null ? null : porEntrega.get(donacion.entregaId());
                if (grupo == null) {
                    grupo = new ArrayList<>();
                    ordenados.add(grupo);
                    if (donacion.entregaId() != null) {
                        porEntrega.put(donacion.entregaId(), grupo);
                    }
                }
                grupo.add(donacion);
            }
            ordenados.sort(Comparator.comparingInt(grupo -> prioridad(grupo.getFirst().estado())));
            return ordenados.stream().map(GrupoDonacionesEntidadDTO::new).toList();
        }

        private static int prioridad(EstadoDonacion estado) {
            return switch (estado) {
                case EN_CAMINO -> 0;
                case LISTA_PARA_ENTREGAR -> 1;
                case ASIGNADA -> 2;
                default -> 3;
            };
        }
    }

    /**
     * Resultado de confirmar una recepción: las fotos pueden quedar pendientes sin deshacer la
     * confirmación.
     */
    public record Confirmacion(boolean fotosPendientes) {}

    public Listado listar(Long entidadId) {
        List<DonacionAsignadaDTO> asignadas = donaciones.obtenerDonacionesAsignadas(entidadId);
        if (asignadas.isEmpty()) return new Listado(List.of(), null);
        List<EntregaEntidadDTO> deLaEntidad;
        try {
            deLaEntidad = entregas.obtenerEntregas(entidadId);
        } catch (RestClientException ex) {
            return new Listado(
                    asignadas,
                    "Logística no está disponible: por ahora no se pueden confirmar recepciones ni cargar fotos.");
        }
        Map<Long, EntregaEntidadDTO> enTraslado = porDonacion(deLaEntidad, EN_TRASLADO);
        Map<Long, EntregaEntidadDTO> entregadas = porDonacion(deLaEntidad, ENTREGADA);
        return new Listado(
                asignadas.stream()
                        .map(
                                donacion -> {
                                    EntregaEntidadDTO entrega =
                                            donacion.estado() == EstadoDonacion.EN_CAMINO
                                                    ? enTraslado.get(donacion.id())
                                                    : donacion.estado() == EstadoDonacion.ENTREGADA
                                                            ? entregadas.get(donacion.id())
                                                            : null;
                                    return entrega == null
                                            ? donacion
                                            : donacion.conEntrega(
                                                    entrega.id(),
                                                    entrega.estado(),
                                                    entrega.donacionIds().size(),
                                                    entrega.fotos() == null
                                                            ? List.of()
                                                            : entrega.fotos());
                                })
                        .toList(),
                null);
    }

    public Confirmacion confirmarRecepcion(
            Long entidadId, Long entregaId, List<MultipartFile> fotos) {
        entregaPropia(entidadId, entregaId, EN_TRASLADO, "Esa entrega ya no está en camino.");
        almacenFotos.validar(fotos);
        entregas.confirmarRecepcion(entregaId);
        List<String> urls = List.of();
        try {
            urls = almacenFotos.guardar(fotos);
            if (urls.isEmpty()) return new Confirmacion(false);
            entregas.cargarFotos(entregaId, urls);
            return new Confirmacion(false);
        } catch (ResponseStatusException ex) {
            // La recepción ya quedó confirmada: las fotos se pueden volver a subir desde la misma
            // pantalla.
            descartarSiRechazadas(urls, ex);
            return new Confirmacion(true);
        }
    }

    public void reportarNoRecibida(Long entidadId, Long entregaId, String motivo) {
        entregaPropia(entidadId, entregaId, EN_TRASLADO, "Esa entrega ya no está en camino.");
        entregas.reportarNoRecibida(entregaId, motivo);
    }

    public void agregarFotos(Long entidadId, Long entregaId, List<MultipartFile> fotos) {
        entregaPropia(
                entidadId,
                entregaId,
                ENTREGADA,
                "Solo se pueden cargar fotos de entregas ya recibidas.");
        List<String> urls = almacenFotos.guardar(fotos);
        if (urls.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Elegí al menos una foto para subir.");
        }
        try {
            entregas.cargarFotos(entregaId, urls);
        } catch (ResponseStatusException ex) {
            descartarSiRechazadas(urls, ex);
            throw ex;
        }
    }

    private void descartarSiRechazadas(List<String> urls, ResponseStatusException ex) {
        if (urls.isEmpty()) return;
        if (ex.getStatusCode().is4xxClientError()) {
            almacenFotos.descartar(urls);
        } else {
            log.debug(
                    "Registro de fotos con resultado incierto; se conservan archivos: cantidad={}",
                    urls.size());
        }
    }

    /**
     * Las acciones llegan con un id de entrega elegido por el navegador: se verifica que sea de
     * esta entidad.
     */
    private void entregaPropia(
            Long entidadId, Long entregaId, String estadoRequerido, String mensajeEstado) {
        List<EntregaEntidadDTO> deLaEntidad;
        try {
            deLaEntidad = entregas.obtenerEntregas(entidadId);
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Logística no está disponible. Probá de nuevo en unos minutos.",
                    ex);
        }
        EntregaEntidadDTO entrega =
                deLaEntidad.stream()
                        .filter(e -> e.id().equals(entregaId))
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "No encontramos esa entrega entre las de tu organización."));
        if (!estadoRequerido.equals(entrega.estado())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, mensajeEstado);
        }
    }

    /** Si una donación figura en más de una entrega con el mismo estado, vale la más reciente. */
    private Map<Long, EntregaEntidadDTO> porDonacion(
            List<EntregaEntidadDTO> deLaEntidad, String estado) {
        Map<Long, EntregaEntidadDTO> resultado = new HashMap<>();
        deLaEntidad.stream()
                .filter(entrega -> estado.equals(entrega.estado()) && entrega.donacionIds() != null)
                .sorted(Comparator.comparing(EntregaEntidadDTO::id))
                .forEach(
                        entrega -> entrega.donacionIds().forEach(id -> resultado.put(id, entrega)));
        return resultado;
    }
}
