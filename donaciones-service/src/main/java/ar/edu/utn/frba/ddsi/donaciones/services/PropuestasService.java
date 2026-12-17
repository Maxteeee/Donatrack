package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Propuestas.PropuestasMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.EjecutarAlgoritmosRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Propuestas.PropuestasResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.PropuestaMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.VinculadorDonacionesNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.PropuestasRepository;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class PropuestasService {

    private final PropuestasRepository propuestasRepository;
    private final DonacionSegmentadaRepository donacionSegmentadaRepository;
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;
    private final PropuestasMapper propuestasMapper;
    private final VinculadorFactory vinculadorFactory;

    public PropuestasService(
            PropuestasRepository propuestasRepository,
            DonacionSegmentadaRepository donacionSegmentadaRepository,
            EntidadBeneficiariaRepository entidadBeneficiariaRepository,
            PropuestasMapper propuestasMapper,
            VinculadorFactory vinculadorFactory) {
        this.propuestasRepository = propuestasRepository;
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
        this.propuestasMapper = propuestasMapper;
        this.vinculadorFactory = vinculadorFactory;
    }

    @Transactional
    public List<PropuestasResponseDTO> ejecutarAlgoritmos(EjecutarAlgoritmosRequestDTO requestDTO) {
        List<DonacionSegmentada> donaciones = buscarDonaciones(requestDTO.donacionSegmentadaId());
        List<EntidadBeneficiaria> entidades = buscarTodasLasEntidades();
        VinculadorDonacionesNecesidades vinculador = vinculadorFactory.crear();

        List<PropuestaMatchmaking> propuestas =
                donaciones.stream()
                        .filter(this::debeEjecutarAlgoritmos)
                        .map(d -> generarOActualizar(d, vinculador, entidades))
                        .toList();

        propuestasRepository.guardarTodas(propuestas);

        return propuestasMapper.toDTOList(propuestas);
    }

    // Para el scheduler
    @Transactional
    public void ejecutarAlgoritmos() {
        List<DonacionSegmentada> donaciones = buscarDonaciones(null);
        List<EntidadBeneficiaria> entidades = buscarTodasLasEntidades();
        VinculadorDonacionesNecesidades vinculador = vinculadorFactory.crear();

        List<PropuestaMatchmaking> propuestas =
                donaciones.stream()
                        .filter(this::debeEjecutarAlgoritmos)
                        .map(d -> generarOActualizar(d, vinculador, entidades))
                        .toList();

        propuestasRepository.guardarTodas(propuestas);
        if (!propuestas.isEmpty())
            LogNegocio.info(
                    log, "Propuestas de asignación actualizadas: cantidad={}", propuestas.size());
    }

    @Transactional(readOnly = true)
    public List<PropuestasResponseDTO> obtenerTodas() {
        return propuestasMapper.toDTOList(propuestasRepository.buscarTodas());
    }

    @Transactional(readOnly = true)
    public PropuestasResponseDTO obtenerPorId(Long id) {
        PropuestaMatchmaking propuestaMatchmaking =
                propuestasRepository
                        .buscarPorId(id)
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se pudo obtener una propuesta con esa donacion"));
        return propuestasMapper.toDTO(propuestaMatchmaking);
    }

    // METODOS
    private List<DonacionSegmentada> buscarDonaciones(Long donacionSegmentadaId) {
        // Si hay id, devuelve la donacion, sino devuelve todas
        if (donacionSegmentadaId == null) {
            return donacionSegmentadaRepository.buscarTodas();
        }
        return List.of(
                donacionSegmentadaRepository
                        .buscarPorId(donacionSegmentadaId)
                        .orElseThrow(
                                () ->
                                        new NotFoundException(
                                                "No se encontro la donacion con ese id")));
    }

    private List<EntidadBeneficiaria> buscarTodasLasEntidades() {
        return entidadBeneficiariaRepository.obtenerTodas();
    }

    private boolean debeEjecutarAlgoritmos(DonacionSegmentada d) {
        Optional<PropuestaMatchmaking> propuesta = propuestasRepository.buscarPorId(d.getId());
        if (propuesta.isEmpty()) {
            return true;
        }
        EstadoPropuesta estado = propuesta.get().getEstado();

        return estado == EstadoPropuesta.VALIDA || estado == EstadoPropuesta.INVALIDA;
    }

    private PropuestaMatchmaking generarOActualizar(
            DonacionSegmentada d,
            VinculadorDonacionesNecesidades vinculador,
            List<EntidadBeneficiaria> entidades) {
        PropuestaMatchmaking nueva = vinculador.aplicarAlgoritmos(d, entidades);
        Optional<PropuestaMatchmaking> existente = propuestasRepository.buscarPorId(d.getId());
        if (existente.isEmpty()) {
            return nueva;
        }
        PropuestaMatchmaking vigente = existente.get();
        vigente.actualizar(nueva.getCoincidencias(), nueva.getRankings());
        return vigente;
    }
}
