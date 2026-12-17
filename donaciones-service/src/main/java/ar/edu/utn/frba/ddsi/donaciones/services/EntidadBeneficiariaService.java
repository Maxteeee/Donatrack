package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.RepresentanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.EntidadBeneficiaria.EntidadBeneficiariaNecesidadesMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Representante;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class EntidadBeneficiariaService {

    private final EntidadBeneficiariaRepository repository;
    private final EntidadBeneficiariaMapper mapper;
    private final DireccionMapper direccionMapper;
    private final MedioDeContactoMapper medioDeContactoMapper;
    private final RepresentanteMapper representanteMapper;
    private final NotificacionesPort notificacionesPort;
    private final DonacionSegmentadaRepository donacionSegmentadaRepository;
    private final EntidadBeneficiariaNecesidadesMapper necesidadesMapper;
    private final GeocodingPort geocodingPort;
    private final ActivadorUsuarios activadorUsuarios;

    public EntidadBeneficiariaService(
            EntidadBeneficiariaRepository repository,
            EntidadBeneficiariaMapper mapper,
            DireccionMapper direccionMapper,
            MedioDeContactoMapper medioDeContactoMapper,
            RepresentanteMapper representanteMapper,
            @Qualifier("notificacionesRestAdapter") NotificacionesPort notificacionesPort,
            DonacionSegmentadaRepository donacionSegmentadaRepository,
            EntidadBeneficiariaNecesidadesMapper necesidadesMapper,
            GeocodingPort geocodingPort,
            ActivadorUsuarios activadorUsuarios) {
        this.geocodingPort = geocodingPort;
        this.repository = repository;
        this.mapper = mapper;
        this.direccionMapper = direccionMapper;
        this.medioDeContactoMapper = medioDeContactoMapper;
        this.representanteMapper = representanteMapper;
        this.notificacionesPort = notificacionesPort;
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
        this.necesidadesMapper = necesidadesMapper;
        this.activadorUsuarios = activadorUsuarios;
    }

    public EntidadBeneficiariaDetalleDTO crear(CrearEntidadBeneficiariaRequestDTO request) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "crear_perfil",
                        "entidad_beneficiaria",
                        () -> {
                            CrearEntidadBeneficiariaRequestDTO saneado =
                                    new CrearEntidadBeneficiariaRequestDTO(
                                            request.razonSocial(),
                                            conCoordenadas(request.direccion()),
                                            request.telefono(),
                                            request.representantes(),
                                            request.tipo());

                            EntidadBeneficiaria entidad = mapper.toEntity(saneado);

                            var resultado =
                                    activadorUsuarios.alta(
                                            request.representantes().stream()
                                                    .map(RepresentanteRegistroDTO::usuarioAuthId)
                                                    .toList(),
                                            () -> {
                                                EntidadBeneficiaria guardada =
                                                        ObservabilidadAlta.actual()
                                                                .etapa(
                                                                        "persistir_perfil",
                                                                        "entidad_beneficiaria",
                                                                        () ->
                                                                                repository.guardar(
                                                                                        entidad));

                                                notificacionesPort
                                                        .sincronizarContactoEntidadBeneficiaria(
                                                                guardada);

                                                return mapper.toResponse(guardada);
                                            },
                                            () -> {
                                                // Si la persistencia falló antes de asignar el id,
                                                // la entidad nunca se
                                                // guardó.
                                                if (entidad.getId() != null) {
                                                    repository.eliminar(entidad.getId());
                                                }
                                            });
                            LogNegocio.info(
                                    log,
                                    "Entidad beneficiaria registrada: entidadId={}",
                                    entidad.getId());
                            return resultado;
                        });
    }

    public EntidadBeneficiariaDetalleDTO buscarPorId(Long id) {

        EntidadBeneficiaria entidad = buscarEntidad(id);

        return mapper.toResponse(entidad);
    }

    public EntidadBeneficiariaDetalleDTO buscarPorUsuarioAuthId(Long usuarioAuthId) {

        EntidadBeneficiaria entidad =
                repository.buscarPorUsuarioAuthId(usuarioAuthId).stream()
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontró una entidad beneficiaria para ese usuario de autenticación"));

        return mapper.toResponse(entidad);
    }

    @Transactional(readOnly = true)
    public List<EntidadBeneficiariaNecesidadesResponseDTO> listarConNecesidadesActivas() {
        List<EntidadBeneficiaria> entidades = repository.obtenerTodas();
        if (entidades.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> totales =
                contarEntregadas(entidades.stream().map(EntidadBeneficiaria::getId).toList());
        return entidades.stream()
                .sorted(Comparator.comparing(EntidadBeneficiaria::getId))
                .map(
                        entidad ->
                                necesidadesMapper.toResponse(
                                        entidad, totales.getOrDefault(entidad.getId(), 0L)))
                .toList();
    }

    @Transactional(readOnly = true)
    public EntidadBeneficiariaNecesidadesResponseDTO buscarConNecesidadesActivas(Long id) {
        EntidadBeneficiaria entidad = buscarEntidad(id);
        long total = contarEntregadas(List.of(id)).getOrDefault(id, 0L);
        return necesidadesMapper.toResponse(entidad, total);
    }

    private Map<Long, Long> contarEntregadas(List<Long> entidadIds) {
        return donacionSegmentadaRepository.contarEntregadasPorEntidades(entidadIds).stream()
                .collect(
                        Collectors.toMap(
                                DonacionSegmentadaRepository.TotalEntregadoPorEntidad::getEntidadId,
                                DonacionSegmentadaRepository.TotalEntregadoPorEntidad::getTotal));
    }

    public void eliminar(Long id) {

        buscarEntidad(id);

        repository.eliminar(id);
        LogNegocio.info(log, "Entidad beneficiaria eliminada: entidadId={}", id);
    }

    public EntidadBeneficiariaDetalleDTO actualizar(
            Long id, ActualizarEntidadBeneficiariaRequestDTO request) {

        EntidadBeneficiaria entidad = buscarEntidad(id);

        if (request.razonSocial() != null) {
            entidad.setRazonSocial(request.razonSocial());
        }

        if (request.direccion() != null) {
            entidad.setDireccion(direccionMapper.toEntity(conCoordenadas(request.direccion())));
        }

        if (request.telefono() != null) {
            entidad.setTelefono(medioDeContactoMapper.toEntity(request.telefono()));
        }

        if (request.tipo() != null) {
            entidad.setTipo(request.tipo());
        }

        EntidadBeneficiaria actualizada = repository.guardar(entidad);

        notificacionesPort.sincronizarContactoEntidadBeneficiaria(actualizada);
        LogNegocio.info(log, "Entidad beneficiaria actualizada: entidadId={}", id);

        return mapper.toResponse(actualizada);
    }

    public EntidadBeneficiariaDetalleDTO agregarRepresentante(Long id, RepresentanteDTO request) {

        EntidadBeneficiaria entidad = buscarEntidad(id);

        Representante representante = representanteMapper.toEntity(request);

        entidad.agregarRepresentante(representante);

        EntidadBeneficiaria actualizada = repository.guardar(entidad);

        return mapper.toResponse(actualizada);
    }

    public List<RepresentanteDTO> obtenerRepresentantes(Long id) {

        EntidadBeneficiaria entidad = buscarEntidad(id);

        return representanteMapper.toDTOList(entidad.getRepresentantes());
    }

    public EntidadBeneficiariaDetalleDTO eliminarRepresentante(Long entidad_id, Long rep_id) {

        EntidadBeneficiaria entidad = buscarEntidad(entidad_id);

        boolean eliminado = entidad.eliminarRepresentanteConId(rep_id);

        if (!eliminado) {
            throw new NotFoundException("Representante no encontrado");
        }

        EntidadBeneficiaria actualizada = repository.guardar(entidad);

        return mapper.toResponse(actualizada);
    }

    // METODOS
    private DireccionDTO conCoordenadas(DireccionDTO direccion) {
        GeocodingPort.Coordenadas coordenadas = geocodingPort.geocodificar(direccion);
        return new DireccionDTO(
                direccion.calle(),
                direccion.altura(),
                direccion.ciudad(),
                direccion.provincia(),
                coordenadas.latitud(),
                coordenadas.longitud());
    }

    private EntidadBeneficiaria buscarEntidad(Long id) {
        return repository
                .buscarPorId(id)
                .orElseThrow(
                        () ->
                                new NotFoundException(
                                        "No se encontro una entidad beneficiaria con ese id"));
    }
}
