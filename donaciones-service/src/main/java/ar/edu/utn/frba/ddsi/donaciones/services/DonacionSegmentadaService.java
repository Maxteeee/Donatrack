package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.CambioEstadoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionAsignadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionSegmentadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.EventoDonacionMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ConfirmarDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.ValidationException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EventoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.PeriodoDestacadas;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.PropuestaMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoTransicionDonacion;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.PropuestasRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class DonacionSegmentadaService {

    private final DonacionSegmentadaRepository donacionSegmentadaRepository;
    private final EventoDonacionMapper eventoDonacionMapper;
    private final CambioEstadoMapper cambioEstadoMapper;
    private final DonacionSegmentadaMapper donacionSegmentadaMapper;
    private final PropuestasRepository propuestasRepository;
    private final NecesidadesRepository necesidadesRepository;
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;
    private final NotificacionesPort notificacionesPort;
    private final IncentivosPort incentivosPort;
    private final DonacionAsignadaMapper donacionLogisticaMapper;

    public DonacionSegmentadaService(
            DonacionSegmentadaRepository donacionSegmentadaRepository,
            EventoDonacionMapper eventoDonacionMapper,
            CambioEstadoMapper cambioEstadoMapper,
            DonacionSegmentadaMapper donacionSegmentadaMapper,
            PropuestasRepository propuestasRepository,
            NecesidadesRepository necesidadesRepository,
            EntidadBeneficiariaRepository entidadBeneficiariaRepository,
            NotificacionesPort notificacionesPort,
            IncentivosPort incentivosPort,
            DonacionAsignadaMapper donacionLogisticaMapper) {
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
        this.eventoDonacionMapper = eventoDonacionMapper;
        this.cambioEstadoMapper = cambioEstadoMapper;
        this.donacionSegmentadaMapper = donacionSegmentadaMapper;
        this.propuestasRepository = propuestasRepository;
        this.necesidadesRepository = necesidadesRepository;
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
        this.notificacionesPort = notificacionesPort;
        this.incentivosPort = incentivosPort;
        this.donacionLogisticaMapper = donacionLogisticaMapper;
    }

    @Transactional(readOnly = true)
    public List<DetalleMapaDTO> detallesMapa(List<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return donacionSegmentadaRepository
                .buscarParaMapa(ids.stream().distinct().toList())
                .stream()
                .map(
                        d ->
                                new DetalleMapaDTO(
                                        d.getId(),
                                        d.getBienes().stream()
                                                .map(
                                                        b ->
                                                                new DetalleMapaDTO.BienMapa(
                                                                        b.getNombre(),
                                                                        b.getDescripcion(),
                                                                        b.getCantidad(),
                                                                        d.getSubCategoria()
                                                                                .getUnidadMedida()
                                                                                .name()))
                                                .toList()))
                .toList();
    }

    @Transactional
    public void aplicarEvento(Long donacionId, ActualizarEstadoDonacionRequestDTO request) {

        if (request.evento() == TipoTransicionDonacion.ASIGNAR
                && (request.entidadId() == null || request.necesidadId() == null)) {
            throw new ValidationException(
                    "Se necesita una entidad y una necesidad a la cual asignarle la donacion");
        }
        if (request.evento() == TipoTransicionDonacion.ENTREGAR && request.entidadId() == null) {
            throw new ValidationException("Se necesita la id de la entidad para la entrega");
        }

        // Bloquear antes de las lecturas del segmento y de su entidad: dos asignaciones
        // a la misma necesidad deben comprobar el compromiso de forma secuencial.
        Necesidad necesidadAsignacion =
                request.evento() == TipoTransicionDonacion.ASIGNAR
                        ? buscarNecesidad(request.necesidadId())
                        : null;

        DonacionSegmentada donacion = buscarDonacionSegmentada(donacionId);

        EventoDonacion evento = eventoDonacionMapper.toEntity(request);

        aplicarEventoEnPropuestas(donacionId, request.evento());
        aplicarEventoEnNecesidades(donacion, request, necesidadAsignacion);

        donacion.aplicarEvento(evento);

        if (request.evento() == TipoTransicionDonacion.ASIGNAR) {
            Instant fechaEmision = Instant.now();
            notificacionesPort.enviarNotificacion(
                    donacion.getDonante(),
                    new ContenidoNotificacionDTO(
                            TipoNotificacion.ASIGNADA,
                            "Donación asignada",
                            "Tu donacion del "
                                    + donacion.getFecha()
                                    + " fue asignada a una entidad beneficiaria",
                            fechaEmision));
            EntidadBeneficiaria entidadBeneficiaria = evento.getEntidadAsignada();
            notificacionesPort.enviarNotificacion(
                    entidadBeneficiaria,
                    new ContenidoNotificacionDTO(
                            TipoNotificacion.ASIGNADA,
                            "Nueva donación asignada",
                            "Se te fue asignada una donación de "
                                    + donacion.getSubCategoria().getNombre(),
                            fechaEmision));
        }

        if (request.evento() == TipoTransicionDonacion.ENTREGAR) {
            ConfirmarDonacionDTO datos =
                    new ConfirmarDonacionDTO(donacionId, LocalDate.now(), request.entidadId());
            incentivosPort.enviarDonacionExitosa(donacion.getDonante().getId(), datos);
        }

        donacionSegmentadaRepository.guardar(donacion);
        LogNegocio.info(
                log,
                "Estado de donación actualizado: donacionId={}, evento={}, entidadId={}",
                donacionId,
                request.evento(),
                request.entidadId());
    }

    public DonacionSegmentadaDetalleResponseDTO buscarPorId(Long id) {

        DonacionSegmentada donacion = buscarDonacionSegmentada(id);

        return donacionSegmentadaMapper.toResponse(donacion);
    }

    @Transactional(readOnly = true)
    public List<DonacionDonanteResponseDTO> listarPorDonante(Long donanteId) {
        return donacionSegmentadaRepository
                .findByDonanteIdOrderByFechaDescIdDesc(donanteId)
                .stream()
                .map(
                        donacion ->
                                new DonacionDonanteResponseDTO(
                                        donacion.getId(),
                                        donacion.getDonacionOrigen().getDescripcion(),
                                        donacion.getSubCategoria().getCategoria().getNombre(),
                                        donacion.getEstadoActual().nombre(),
                                        donacion.getEntidadAsignada() == null
                                                ? null
                                                : donacion.getEntidadAsignada().getRazonSocial(),
                                        donacion.getFecha(),
                                        donacion.getSubCategoria().getNombre(),
                                        donacion.getBienes().stream()
                                                .map(
                                                        bien ->
                                                                new DonacionDonanteResponseDTO
                                                                        .BienDonanteResponseDTO(
                                                                        bien.getNombre(),
                                                                        bien.getCantidad(),
                                                                        bien.getSubCategoria()
                                                                                .getUnidadMedida()
                                                                                .name(),
                                                                        bien.getDescripcion(),
                                                                        bien.getFoto()))
                                                .toList()))
                .toList();
    }

    public List<ActualizarEstadoDonacionResponseDTO> obtenerHistorial(Long id) {

        DonacionSegmentada donacion = buscarDonacionSegmentada(id);

        return cambioEstadoMapper.toResponseList(donacion.getHistorial());
    }

    public List<DonacionAsignadaResponseDTO> listarPorEstado(String estado) {

        return donacionSegmentadaRepository.buscarTodas().stream()
                .filter(d -> d.getEstadoActual() != null)
                .filter(d -> d.getEstadoActual().nombre().equalsIgnoreCase(estado))
                .filter(d -> d.getEntidadAsignada() != null)
                .map(donacionLogisticaMapper::toDTO)
                .toList();
    }

    public List<DonacionDepositoResponseDTO> listarParaGestion(
            String estado, LocalDate fechaVencimiento) {

        return donacionSegmentadaRepository.buscarTodas().stream()
                .filter(d -> d.getEstadoActual() != null)
                .filter(
                        d ->
                                estado == null
                                        || estado.isBlank()
                                        || d.getEstadoActual().nombre().equalsIgnoreCase(estado))
                .filter(
                        d ->
                                fechaVencimiento == null
                                        || fechaVencimiento.equals(d.getFechaVencimiento()))
                .sorted(Comparator.comparing(DonacionSegmentada::getId))
                .map(donacionSegmentadaMapper::toDepositoResponse)
                .toList();
    }

    @Transactional
    public void actualizarDestacada(Long id, boolean esDestacada) {
        DonacionSegmentada donacion = buscarDonacionSegmentada(id);
        if (esDestacada
                && (donacion.getEstadoActual() == null
                        || !"Entregada".equals(donacion.getEstadoActual().nombre())
                        || donacion.getEntidadAsignada() == null
                        || !PeriodoDestacadas.incluye(
                                donacion.getFecha(), PeriodoDestacadas.hoy()))) {
            throw new BusinessRuleException(
                    "Solo se pueden destacar donaciones entregadas con entidad asignada y registradas en los últimos 30 días.");
        }
        donacion.setEsDestacada(esDestacada);
        donacionSegmentadaRepository.guardar(donacion);
    }

    // METODOS
    private DonacionSegmentada buscarDonacionSegmentada(Long id) {
        return donacionSegmentadaRepository
                .buscarPorId(id)
                .orElseThrow(
                        () -> new NotFoundException("No se pudo encontrar la donacion con ese id"));
    }

    private void aplicarEventoEnPropuestas(Long donacionId, TipoTransicionDonacion evento) {
        PropuestaMatchmaking propuesta =
                propuestasRepository
                        .buscarPorId(donacionId)
                        .orElseThrow(
                                () ->
                                        new ValidationException(
                                                "No se puede aplicar un evento a una donacion sin propuesta"));
        // La propuesta se usa en la primera asignacion; despues se puede cambiar la entidad sin
        // volver a usarla
        if (evento == TipoTransicionDonacion.ASIGNAR && !propuesta.esUsada()) {
            propuesta.usar();
        }
        if (evento == TipoTransicionDonacion.VOLVER_A_DEPOSITO) {
            propuesta.invalidar();
        }
        if (evento == TipoTransicionDonacion.VENCER) {
            propuesta.setEstado(EstadoPropuesta.FINALIZADA);
        }
        // Al restaurar una vencida vuelve a quedar disponible para asignar
        if (evento == TipoTransicionDonacion.RESTAURAR) {
            propuesta.setEstado(EstadoPropuesta.VALIDA);
        }
        propuestasRepository.guardar(propuesta);
    }

    private void aplicarEventoEnNecesidades(
            DonacionSegmentada donacion,
            ActualizarEstadoDonacionRequestDTO request,
            Necesidad necesidad) {
        if (request.evento() == TipoTransicionDonacion.ASIGNAR) {
            necesidadEsDeEntidad(necesidad, request.entidadId());
            if (!necesidad.admiteNuevasAsignaciones()) {
                throw new BusinessRuleException(
                        "La necesidad ya tiene su cantidad objetivo comprometida y no admite nuevas asignaciones");
            }
            // Si ya estaba asignada, deja de contar para la necesidad de la entidad anterior
            if (donacion.getEntidadAsignada() != null) {
                donacion.getEntidadAsignada()
                        .getNecesidades()
                        .forEach(
                                n ->
                                        n.getEtapas()
                                                .forEach(e -> e.getDonaciones().remove(donacion)));
            }
            necesidad.nuevaDonacion(donacion);
        }
    }

    private Necesidad buscarNecesidad(Long id) {
        return necesidadesRepository
                .buscarParaAsignar(id)
                .orElseThrow(
                        () ->
                                new NotFoundException(
                                        "No se pudo encontrar la necesidad con ese id"));
    }

    private void necesidadEsDeEntidad(Necesidad necesidad, Long entidad_id) {
        EntidadBeneficiaria entidadBeneficiaria =
                entidadBeneficiariaRepository
                        .buscarPorId(entidad_id)
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontro una entidad con ese id"));
        if (!entidadBeneficiaria.tieneNecesidad(necesidad)) {
            throw new ValidationException("Esa necesidad no es de esa entidad");
        }
    }

    @Transactional
    public void aplicarEventoEnMasa(ActualizarEstadosDonacionesEnMasaRequestDTO request) {
        for (Long id : request.donacionIds()) {
            ActualizarEstadoDonacionRequestDTO individualRequest =
                    new ActualizarEstadoDonacionRequestDTO(
                            request.evento(),
                            request.motivo(),
                            request.necesidadId(),
                            request.entidadId());

            this.aplicarEvento(id, individualRequest);
        }
    }
}
