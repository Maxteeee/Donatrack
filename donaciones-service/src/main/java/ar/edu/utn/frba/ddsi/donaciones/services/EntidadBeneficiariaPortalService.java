package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoEventoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoPaginaDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.SeguimientoSegmentoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.DonacionEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.NecesidadEntidadResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.ValidationException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.CambioEstado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Periodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.estadosDonaciones.EnTraslado;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionEntidadRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lecturas que necesita el portal de la entidad beneficiaria: sus necesidades, donaciones y
 * traslados.
 */
@Service
@Transactional(readOnly = true)
public class EntidadBeneficiariaPortalService {
    private static final int TAMANIO_PAGINA = 20;
    private static final String ESTADO_ASIGNADA = "Asignada";

    private final EntidadBeneficiariaRepository entidades;
    private final DonacionEntidadRepository donaciones;
    private final ZoneId zonaOrigen;

    public EntidadBeneficiariaPortalService(
            EntidadBeneficiariaRepository entidades,
            DonacionEntidadRepository donaciones,
            @Value("${app.seguimiento.zona-origen:}") String zonaOrigen) {
        this.entidades = entidades;
        this.donaciones = donaciones;
        this.zonaOrigen = zonaOrigen.isBlank() ? ZoneId.systemDefault() : ZoneId.of(zonaOrigen);
    }

    public List<NecesidadEntidadResponseDTO> listarNecesidades(Long entidadId) {
        return buscarEntidad(entidadId).getNecesidades().stream()
                .sorted(Comparator.comparing(Necesidad::getId).reversed())
                .map(this::aNecesidad)
                .toList();
    }

    public List<DonacionEntidadResponseDTO> listarDonaciones(Long entidadId) {
        comprobarEntidad(entidadId);
        return donaciones.buscarPorEntidad(entidadId).stream().map(this::aDonacion).toList();
    }

    public List<SeguimientoSegmentoDTO> obtenerTraslados(Long entidadId) {
        comprobarEntidad(entidadId);
        return donaciones.buscarPorEntidadYEstado(entidadId, new EnTraslado()).stream()
                .map(
                        d ->
                                new SeguimientoSegmentoDTO(
                                        d.getId(),
                                        d.getSubCategoria().getNombre(),
                                        d.getEntidadAsignada().getId(),
                                        d.getEntidadAsignada().getRazonSocial()))
                .toList();
    }

    public SeguimientoPaginaDTO obtenerEventos(Long entidadId, String cursor) {
        comprobarEntidad(entidadId);
        Cursor desde = decodificar(cursor);
        var filas =
                donaciones.buscarEventosSeguimiento(
                        entidadId,
                        desde.fecha(),
                        desde.id(),
                        PageRequest.of(0, TAMANIO_PAGINA + 1));
        var visibles = filas.stream().limit(TAMANIO_PAGINA).toList();
        var eventos =
                visibles.stream()
                        .map(
                                e ->
                                        new SeguimientoEventoResponseDTO(
                                                e.getId(),
                                                e.getDonacionSegmentadaId(),
                                                switch (e.getEstadoNuevo()) {
                                                    case "EnTraslado" -> "INICIO";
                                                    case "Entregada" -> "ENTREGADA";
                                                    case "EntregaFallida" -> "NO_ENTREGADA";
                                                    default ->
                                                            throw new IllegalStateException(
                                                                    "Transición fuera del contrato de seguimiento");
                                                },
                                                e.getFecha().atZone(zonaOrigen).toOffsetDateTime(),
                                                e.getMotivo()))
                        .toList();
        boolean hayMas = filas.size() > TAMANIO_PAGINA;
        String siguiente =
                hayMas
                        ? codificar(visibles.getLast().getFecha(), visibles.getLast().getId())
                        : null;
        return new SeguimientoPaginaDTO(eventos, siguiente, hayMas);
    }

    private NecesidadEntidadResponseDTO aNecesidad(Necesidad necesidad) {
        var subcategoria = necesidad.getSubcategoria();
        Periodo periodo = necesidad.getPeriodoNecesidad();
        var etapa = necesidad.getEtapaActual();
        return new NecesidadEntidadResponseDTO(
                necesidad.getId(),
                subcategoria.getCategoria().getNombre(),
                subcategoria.getNombre(),
                subcategoria.getUnidadMedida(),
                necesidad.getTipo(),
                necesidad.getDescripcion(),
                necesidad.getCantidadSolicitada(),
                etapa.getCantidadRecibida(),
                necesidad.getFechaCreacion(),
                necesidad.estaSatisfecha(),
                periodo == null ? null : periodo.getTipo(),
                periodo == null ? null : periodo.getCantidad(),
                etapa.getCantidadComprometida(),
                etapa.getCantidadObjetivo(),
                etapa.getFechaInicio(),
                etapa.getFechaFin());
    }

    private DonacionEntidadResponseDTO aDonacion(DonacionSegmentada donacion) {
        var subcategoria = donacion.getSubCategoria();
        // Una donación puede reasignarse tras una entrega fallida: vale la última asignación.
        LocalDateTime fechaAsignacion =
                donacion.getHistorial().stream()
                        .filter(cambio -> ESTADO_ASIGNADA.equals(cambio.getEstadoNuevo()))
                        .map(CambioEstado::getFecha)
                        .max(Comparator.naturalOrder())
                        .orElse(null);
        return new DonacionEntidadResponseDTO(
                donacion.getId(),
                donacion.getDonacionOrigen().getDescripcion(),
                subcategoria.getCategoria().getNombre(),
                subcategoria.getNombre(),
                donacion.getEstadoActual().nombre(),
                donacion.getDonante().nombre(),
                donacion.getCantidadTotal(),
                subcategoria.getUnidadMedida(),
                donacion.getFecha(),
                fechaAsignacion);
    }

    private record Cursor(LocalDateTime fecha, Long id) {}

    private Cursor decodificar(String cursor) {
        if (cursor == null || cursor.isBlank()) return new Cursor(null, null);
        try {
            String[] partes =
                    new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8)
                            .split("\\|", -1);
            if (partes.length != 2) throw new IllegalArgumentException();
            Long id = Long.valueOf(partes[1]);
            if (id <= 0) throw new IllegalArgumentException();
            return new Cursor(LocalDateTime.parse(partes[0]), id);
        } catch (IllegalArgumentException | DateTimeParseException ex) {
            throw new ValidationException("Cursor de historial inválido");
        }
    }

    private String codificar(LocalDateTime fecha, Long id) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString((fecha + "|" + id).getBytes(StandardCharsets.UTF_8));
    }

    private EntidadBeneficiaria buscarEntidad(Long id) {
        return entidades.buscarPorId(id).orElseThrow(() -> entidadNoEncontrada(id));
    }

    private void comprobarEntidad(Long id) {
        if (!entidades.existsById(id)) throw entidadNoEncontrada(id);
    }

    private NotFoundException entidadNoEncontrada(Long id) {
        return new NotFoundException("Entidad beneficiaria no encontrada con id: " + id);
    }
}
