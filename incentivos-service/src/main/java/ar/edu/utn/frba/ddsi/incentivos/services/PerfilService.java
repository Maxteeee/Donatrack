package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ContenidoNotificacionDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.PerfilRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.*;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilAlreadyExistsException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoEvento;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.enums.TipoNotificacion;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@AllArgsConstructor
public class PerfilService {

    private final PerfilRepository perfilMemoryRepository;
    private final CategoriaService categoriaService;
    private final ProgresoMisionMapper progresoMisionMapper;
    private final PerfilMapper perfilMapper;
    private final DonacionMapper donacionMapper;
    private final NotificacionesPort notificacionesPort;
    private final DifusorDeHitosService difusorDeHitosService;

    @Transactional
    public PerfilResponseDTO crearPerfil(PerfilRequestDTO request) {
        return ObservabilidadAlta.actual()
                .etapa(
                        "persistir_incentivos",
                        "donante",
                        () -> {
                            if (perfilMemoryRepository
                                    .findByDonanteId(request.donanteId())
                                    .isPresent()) {
                                throw new PerfilAlreadyExistsException(request.donanteId());
                            }

                            Categoria primerCategoria = categoriaService.obtenerPrimerCategoria();

                            Perfil perfil =
                                    new Perfil(
                                            request.donanteId(), primerCategoria, request.nombre());

                            perfilMemoryRepository.save(perfil);

                            LogNegocio.info(
                                    log,
                                    "Perfil de incentivos creado: donanteId={}",
                                    request.donanteId());

                            return perfilMapper.toResponseDTO(perfil);
                        });
    }

    @Transactional(readOnly = true)
    public PerfilResponseDTO obtenerPerfil(Long id) {
        Perfil perfil = buscarPerfil(id);
        return perfilMapper.toResponseDTO(perfil);
    }

    @Transactional
    public void registrar(Long id, RegistrarDonacionRequestDTO request) {
        Perfil perfil = buscarPerfil(id);
        // El aviso puede llegar más de una vez (outbox + RabbitMQ): no sumar dos veces la donación.
        if (perfil.tieneDonacion(request.donacionId())) {
            LogNegocio.info(
                    log,
                    "Donación ya registrada en incentivos: donanteId={}, donacionId={}",
                    id,
                    request.donacionId());
            return;
        }
        Donacion donacion = donacionMapper.toEntity(request);

        Categoria categoriaAnterior = perfil.getCategoria();
        Set<String> misionesAnterior =
                perfil.getMisionesCompletadas().stream()
                        .map(pm -> pm.getMision().getNombre())
                        .collect(Collectors.toSet());

        perfil.registrar(donacion); // solo métricas

        ProgresoMision misionActual = perfil.getMisionEnDesarrollo();
        if (misionActual != null) {
            EventoIncentivo evento =
                    new EventoIncentivo(
                            donacion.getIdDonacionExterno(),
                            donacion.getFecha(),
                            (int) donacion.totalBienes(),
                            donacion.categorias(),
                            TipoEvento.DONACION_REGISTRADA);

            boolean seCompleto = misionActual.progresar(evento);

            if (seCompleto) {
                // progresar ya completó esta misión; avanzar usando su referencia.
                perfil.avanzarMision(misionActual.getMision());
                perfil.getMetricaPeriodoActual().incrementarMisiones();
            }
        }

        verificarHitosYNotificar(perfil, categoriaAnterior, misionesAnterior);

        perfilMemoryRepository.save(perfil);
    }

    @Transactional(readOnly = true)
    public boolean tieneDonacionRegistrada(Long donanteId, Long donacionId) {
        return buscarPerfil(donanteId).tieneDonacion(donacionId);
    }

    @Transactional
    public void confirmar(Long id, ConfirmarDonacionRequestDTO request) {
        Perfil perfil = buscarPerfil(id);

        Categoria categoriaAnterior = perfil.getCategoria();
        Set<String> misionesAnterior =
                perfil.getMisionesCompletadas().stream()
                        .map(pm -> pm.getMision().getNombre())
                        .collect(Collectors.toSet());

        perfil.confirmar(request.donacionId(), request.entidadId(), request.fecha());

        verificarHitosYNotificar(perfil, categoriaAnterior, misionesAnterior);

        perfilMemoryRepository.save(perfil);
    }

    private void verificarHitosYNotificar(
            Perfil perfil, Categoria categoriaAnterior, Set<String> misionesAnterior) {
        verificarYNotificarMisiones(perfil, misionesAnterior);
        verificarYNotificarCategoria(perfil, categoriaAnterior);
    }

    private void verificarYNotificarMisiones(Perfil perfil, Set<String> misionesAnterior) {
        List<ProgresoMision> misionesRecienCompletadas =
                perfil.getMisionesCompletadas().stream()
                        .filter(pm -> !misionesAnterior.contains(pm.getMision().getNombre()))
                        .toList();

        for (ProgresoMision nueva : misionesRecienCompletadas) {

            Mision misionCompletada = nueva.getMision();

            String nombreMision = misionCompletada.getNombre();
            String descripcionInsignia = misionCompletada.getInsignia().getTextoDescriptivo();

            String msjMision =
                    "¡Felicitaciones "
                            + perfil.getNombre()
                            + "! Has obtenido una insignia por completar la mision: "
                            + nombreMision;
            notificacionesPort.enviarNotificacion(
                    perfil,
                    new ContenidoNotificacionDTO(
                            TipoNotificacion.MISION_CUMPLIDA,
                            "Misión cumplida",
                            msjMision,
                            Instant.now()));
            LogNegocio.info(
                    log,
                    "Misión cumplida: donanteId={}, misionId={}",
                    perfil.getDonanteId(),
                    misionCompletada.getId());

            HitoAlcanzado hitoMision =
                    new HitoAlcanzado(
                            perfil, perfil.getNombre(), nombreMision, descripcionInsignia);
            difusorDeHitosService.notificarHitoAlcanzado(hitoMision);
        }
    }

    private void verificarYNotificarCategoria(Perfil perfil, Categoria categoriaAnterior) {
        Categoria categoriaNueva = perfil.getCategoria();
        if (!categoriaAnterior.getNombre().equals(categoriaNueva.getNombre())) {
            String msjCategoria =
                    "¡Increíble "
                            + perfil.getNombre()
                            + "! Has ascendido a la categoría "
                            + categoriaNueva.getNombre()
                            + ".";
            notificacionesPort.enviarNotificacion(
                    perfil,
                    new ContenidoNotificacionDTO(
                            TipoNotificacion.CAMBIO_CATEGORIA,
                            "Subiste de categoría",
                            msjCategoria,
                            Instant.now()));
            LogNegocio.info(
                    log,
                    "Categoría actualizada: donanteId={}, categoriaAnteriorId={}, categoriaNuevaId={}",
                    perfil.getDonanteId(),
                    categoriaAnterior.getId(),
                    categoriaNueva.getId());
        }
    }

    @Transactional(readOnly = true)
    public MetricasAcumuladasResponseDTO obtenerMetricasAcumuladas(Long id) {
        Perfil perfil = buscarPerfil(id);
        return new MetricasAcumuladasResponseDTO(
                perfil.getTotalDonaciones(),
                perfil.getTotalDonacionesExitosas(),
                perfil.getTotalBienesDonados(),
                perfil.getCantidadOrganizacionesAyudadas());
    }

    @Transactional(readOnly = true)
    public MetricasMensualesResponseDTO obtenerMetricasActuales(Long id) {
        Perfil perfil = buscarPerfil(id);
        MetricaMensual metrica = perfil.getMetricaPeriodoActual();
        return new MetricasMensualesResponseDTO(
                metrica.getPeriodo(),
                metrica.cantidadDonaciones(),
                metrica.cantidadDonacionesExitosas(),
                metrica.totalBienes(),
                metrica.cantidadOrganizacionesAyudadas(),
                metrica.getCantidadMisiones());
    }

    @Transactional(readOnly = true)
    public MisionesResponseDTO obtenerMisiones(Long id, boolean completadas) {
        Perfil perfil = buscarPerfil(id);
        if (completadas) {
            return progresoMisionMapper.toResponseDTO(perfil.getMisionesCompletadas());
        }

        return progresoMisionMapper.toResponseDTOPendientes(misionesPendientes(perfil));
    }

    @Transactional(readOnly = true)
    public List<MisionesCompletadasRankingResponseDTO>
            obtenerCantidadMisionesCompletadasDelPeriodoDeCadaPerfil() {
        return perfilMemoryRepository.findAll().stream()
                .map(
                        perfil ->
                                new MisionesCompletadasRankingResponseDTO(
                                        perfil.getId(),
                                        perfil.getNombre(),
                                        perfil.getMetricaPeriodoActual().getCantidadMisiones()))
                .toList();
    }

    private List<Mision> misionesPendientes(Perfil perfil) {
        Set<String> nombresCompletadas =
                perfil.getMisionesCompletadas().stream()
                        .map(pm -> pm.getMision().getNombre())
                        .collect(Collectors.toSet());

        return perfil.getCategoria().getMisiones().stream()
                .filter(m -> !nombresCompletadas.contains(m.getNombre()))
                .toList();
    }

    private Perfil buscarPerfil(Long donanteId) {
        return perfilMemoryRepository
                .findByDonanteId(donanteId)
                .orElseThrow(() -> new PerfilNotFoundException(donanteId));
    }
}
