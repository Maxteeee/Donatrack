package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.DireccionMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.MedioDeContactoMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Compartidos.RepresentanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donante.DonanteMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.MedioDeContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.RepresentanteRegistroDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Donante.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.*;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class DonanteService {

    private final DonanteRepository donanteRepository;
    private final DonanteMapper donanteMapper;
    private final DireccionMapper direccionMapper;
    private final MedioDeContactoMapper medioDeContactoMapper;
    private final RepresentanteMapper representanteMapper;
    private final IncentivosPort incentivosPort;
    private final NotificacionesPort notificacionesPort;
    private final GeocodingPort geocodingPort;
    private final ActivadorUsuarios activadorUsuarios;

    public DonanteService(
            DonanteRepository donanteRepository,
            DonanteMapper donanteMapper,
            DireccionMapper direccionMapper,
            MedioDeContactoMapper medioDeContactoMapper,
            RepresentanteMapper representanteMapper,
            IncentivosPort incentivosPort,
            @Qualifier("notificacionesRestAdapter") NotificacionesPort notificacionesPort,
            GeocodingPort geocodingPort,
            ActivadorUsuarios activadorUsuarios) {
        this.donanteRepository = donanteRepository;
        this.donanteMapper = donanteMapper;
        this.direccionMapper = direccionMapper;
        this.medioDeContactoMapper = medioDeContactoMapper;
        this.representanteMapper = representanteMapper;
        this.incentivosPort = incentivosPort;
        this.notificacionesPort = notificacionesPort;
        this.geocodingPort = geocodingPort;
        this.activadorUsuarios = activadorUsuarios;
    }

    public List<DonanteResumenDTO> listar() {
        return donanteRepository.findAll().stream()
                .map(
                        d ->
                                new DonanteResumenDTO(
                                        d.getId(),
                                        d.nombre(),
                                        d.getTipoDocumento(),
                                        d.getDocumento()))
                .toList();
    }

    public List<DonanteResumenDTO> buscar(String texto) {
        return donanteRepository.buscarPorTexto(texto.trim(), PageRequest.of(0, 20)).stream()
                .map(
                        d ->
                                new DonanteResumenDTO(
                                        d.getId(),
                                        d.nombre(),
                                        d.getTipoDocumento(),
                                        d.getDocumento()))
                .toList();
    }

    public DonanteDetalleDTO crearHumano(CrearDonanteHumanoRequestDTO request) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "crear_perfil",
                        "donante_humano",
                        () -> {
                            DonanteHumano donante =
                                    new DonanteHumano(
                                            medioDeContactoMapper.toEntityList(
                                                    request.mediosDeContacto()),
                                            request.tipoDocumento(),
                                            request.documento(),
                                            request.nombre(),
                                            request.apellido(),
                                            new FechaNacimiento(request.fechaNacimiento()),
                                            request.genero(),
                                            direccionMapper.toEntity(
                                                    conCoordenadas(request.direccion())));

                            donante.setUsuarioAuthId(request.usuarioAuthId());

                            var resultado =
                                    activadorUsuarios.alta(
                                            Collections.singletonList(request.usuarioAuthId()),
                                            () -> {
                                                ObservabilidadAlta.actual()
                                                        .etapa(
                                                                "persistir_perfil",
                                                                "donante",
                                                                () ->
                                                                        donanteRepository.guardar(
                                                                                donante));

                                                notificacionesPort.sincronizarContactoDonante(
                                                        donante);
                                                incentivosPort.notificarNuevoDonante(
                                                        donante.getId(), donante.nombre());

                                                return donanteMapper.toResponse(donante);
                                            },
                                            () -> compensarEliminacion(donante.getId()));
                            LogNegocio.info(
                                    log,
                                    "Donante registrado: donanteId={}, tipo=HUMANO",
                                    donante.getId());
                            return resultado;
                        });
    }

    public DonanteDetalleDTO crearJuridico(CrearDonanteJuridicoRequestDTO request) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "crear_perfil",
                        "donante_juridico",
                        () -> {
                            DonanteJuridico donante =
                                    new DonanteJuridico(
                                            medioDeContactoMapper.toEntityList(
                                                    request.mediosDeContacto()),
                                            request.tipoDocumento(),
                                            request.documento(),
                                            request.razonSocial(),
                                            new Rubro(request.rubro()),
                                            request.tipoJuridico(),
                                            representanteMapper.toEntityListRegistro(
                                                    request.representantes()));
                            donante.setDireccion(
                                    direccionMapper.toEntity(conCoordenadas(request.direccion())));

                            var resultado =
                                    activadorUsuarios.alta(
                                            request.representantes().stream()
                                                    .map(RepresentanteRegistroDTO::usuarioAuthId)
                                                    .toList(),
                                            () -> {
                                                ObservabilidadAlta.actual()
                                                        .etapa(
                                                                "persistir_perfil",
                                                                "donante",
                                                                () ->
                                                                        donanteRepository.guardar(
                                                                                donante));

                                                notificacionesPort.sincronizarContactoDonante(
                                                        donante);
                                                incentivosPort.notificarNuevoDonante(
                                                        donante.getId(), donante.nombre());

                                                return donanteMapper.toResponse(donante);
                                            },
                                            () -> compensarEliminacion(donante.getId()));
                            LogNegocio.info(
                                    log,
                                    "Donante registrado: donanteId={}, tipo=JURIDICO",
                                    donante.getId());
                            return resultado;
                        });
    }

    public DonanteDetalleDTO agregarMedioDeContacto(
            Long donanteId, CrearMedioContactoRequestDTO request) {

        Donante donante = buscarDonante(donanteId);

        donante.interactuar();

        MedioDeContacto medio = medioDeContactoMapper.toEntity(request.nuevoMedio());

        donante.agregarMedioDeContacto(medio, request.setAsDefault());

        donanteRepository.guardar(donante);

        notificacionesPort.sincronizarContactoDonante(donante);
        if (request.setAsDefault()) {
            incentivosPort.notificarNuevoDonante(donanteId, donante.nombre());
        }

        return donanteMapper.toResponse(donante);
    }

    public DonanteDetalleDTO agregarRepresentante(Long donanteId, RepresentanteDTO request) {

        Donante donante = buscarDonante(donanteId);

        donante.interactuar();

        if (!(donante instanceof DonanteJuridico donanteJuridico)) {
            throw new BusinessRuleException(
                    "Solo los donantes juridicos pueden tener representantes");
        }

        Representante representante = representanteMapper.toEntity(request);

        donanteJuridico.agregarRepresentante(representante);

        donanteRepository.guardar(donanteJuridico);

        return donanteMapper.toResponse(donanteJuridico);
    }

    public DonanteDetalleDTO buscarPorId(Long id) {

        Donante donante = buscarDonante(id);

        return donanteMapper.toResponse(donante);
    }

    public DonanteDetalleDTO buscarPorUsuarioAuthId(Long usuarioAuthId) {

        Donante donante =
                donanteRepository.buscarPorUsuarioAuthId(usuarioAuthId).stream()
                        .findFirst()
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontró un donante para ese usuario de autenticación"));

        return donanteMapper.toResponse(donante);
    }

    public List<RepresentanteResponseDTO> obtenerRepresentantes(Long donanteId) {

        Donante donante = buscarDonante(donanteId);

        if (!(donante instanceof DonanteJuridico donanteJuridico)) {
            throw new BusinessRuleException(
                    "Solo los donantes juridicos pueden tener representantes");
        }

        return representanteMapper.toResponseDTOList(donanteJuridico.getRepresentantes());
    }

    public DonanteDetalleDTO actualizarMedios(Long id, ActualizarMediosRequestDTO request) {

        Donante donante = buscarDonante(id);

        donante.actualizarMedios(medioDeContactoMapper.toEntityList(request.mediosDeContacto()));

        donanteRepository.guardar(donante);

        notificacionesPort.sincronizarContactoDonante(donante);
        incentivosPort.notificarNuevoDonante(id, donante.nombre());

        return donanteMapper.toResponse(donante);
    }

    public DonanteDetalleDTO actualizarMedioDeContacto(
            Long donanteId, Long medioId, MedioDeContactoDTO request) {
        Donante donante = buscarDonante(donanteId);
        donante.interactuar();

        donante.actualizarMedioDeContacto(medioId, request.tipo(), request.valor());

        donanteRepository.guardar(donante);

        notificacionesPort.sincronizarContactoDonante(donante);

        return donanteMapper.toResponse(donante);
    }

    public void eliminar(Long id) {

        Donante donante = buscarDonante(id);

        donanteRepository.eliminar(donante.getId());
        LogNegocio.info(log, "Donante eliminado: donanteId={}", id);
    }

    public DonanteDetalleDTO eliminarMedioDeContacto(Long donanteId, Long medioId) {
        // No se puede eliminar el medio default, entonces no envio a incentivos nada
        Donante donante = buscarDonante(donanteId);
        donante.interactuar();
        MedioDeContacto medio =
                donante.medioDeContactoConId(medioId)
                        .orElseThrow(() -> new NotFoundException("Medio no encontrado"));
        donante.eliminarMedioDeContacto(medio);
        donanteRepository.guardar(donante);
        return donanteMapper.toResponse(donante);
    }

    public DonanteDetalleDTO eliminarRepresentante(Long donanteId, Long representanteId) {

        Donante donante = buscarDonante(donanteId);

        donante.interactuar();

        if (!(donante instanceof DonanteJuridico donanteJuridico)) {
            throw new BusinessRuleException(
                    "Solo los donantes juridicos pueden tener representantes");
        }

        Representante representante =
                donanteJuridico
                        .representanteConId(representanteId)
                        .orElseThrow(() -> new NotFoundException("Representante no encontrado"));
        donanteJuridico.eliminarRepresentante(representante);
        donanteRepository.guardar(donanteJuridico);
        return donanteMapper.toResponse(donanteJuridico);
    }

    // ENDPOINT PARA PROBAR LA INACTIVADA ---- SACAR DESPUES
    public void inactivar(Long id) {
        Donante donante = buscarDonante(id);
        donante.setUltimaInteraccion(LocalDate.now().minusMonths(1));
        donanteRepository.guardar(donante);
    }

    // METODOS
    /**
     * Completa la dirección con sus coordenadas antes de persistir: el alta viaja sin latitud ni
     * longitud (el formulario no las pide) y las direcciones se guardan con ambas columnas
     * obligatorias. La geocodificación es best-effort: si el servicio externo no responde o no
     * encuentra la dirección, se guarda el donante igual que la importación por CSV, sin
     * coordenadas, para que un fallo de geocodificación no impida registrar al donante.
     */
    private DireccionDTO conCoordenadas(DireccionDTO direccion) {
        try {
            GeocodingPort.Coordenadas coordenadas = geocodingPort.geocodificar(direccion);
            return new DireccionDTO(
                    direccion.calle(),
                    direccion.altura(),
                    direccion.ciudad(),
                    direccion.provincia(),
                    coordenadas.latitud(),
                    coordenadas.longitud());
        } catch (RuntimeException e) {
            log.warn(
                    "No se pudo geocodificar la dirección {} {}, {} {}. Se guarda el donante sin coordenadas.",
                    direccion.calle(),
                    direccion.altura(),
                    direccion.ciudad(),
                    direccion.provincia(),
                    e);
            return new DireccionDTO(
                    direccion.calle(),
                    direccion.altura(),
                    direccion.ciudad(),
                    direccion.provincia(),
                    null,
                    null);
        }
    }

    // Si la persistencia falla antes de asignar el id, no hay perfil guardado que compensar.
    private void compensarEliminacion(Long donanteId) {
        if (donanteId != null) {
            donanteRepository.eliminar(donanteId);
        }
    }

    private Donante buscarDonante(Long id) {
        return donanteRepository
                .buscarPorId(id)
                .orElseThrow(
                        () -> new NotFoundException("No se pudo encontrar el donante con ese id"));
    }
}
