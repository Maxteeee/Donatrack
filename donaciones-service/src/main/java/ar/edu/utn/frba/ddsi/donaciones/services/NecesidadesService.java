package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.NecesidadesMapper;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Necesidades.PeriodoMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.ActualizarNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.CrearNecesidadRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Necesidades.NecesidadesResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.EstadoPropuesta;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.PropuestaMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.PropuestasRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriasRepository;
import java.time.LocalDate;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class NecesidadesService {

    private final SubcategoriasRepository subcategoriasRepository;
    private final NecesidadesMapper necesidadesMapper;
    private final PeriodoMapper periodoMapper;
    private final NecesidadesRepository necesidadesRepository;
    private final PropuestasRepository propuestasRepository;
    private final EntidadBeneficiariaRepository entidadBeneficiariaRepository;

    public NecesidadesService(
            SubcategoriasRepository subcategoriasRepository,
            NecesidadesMapper necesidadesMapper,
            PeriodoMapper periodoMapper,
            NecesidadesRepository necesidadesRepository,
            PropuestasRepository propuestasRepository,
            EntidadBeneficiariaRepository entidadBeneficiariaRepository) {
        this.subcategoriasRepository = subcategoriasRepository;
        this.necesidadesMapper = necesidadesMapper;
        this.periodoMapper = periodoMapper;
        this.necesidadesRepository = necesidadesRepository;
        this.propuestasRepository = propuestasRepository;
        this.entidadBeneficiariaRepository = entidadBeneficiariaRepository;
    }

    @Transactional(readOnly = true)
    public Page<NecesidadesResponseDTO> obtenerTodas(
            TipoNecesidad tipo, Long subcategoriaId, Pageable pageable) {

        Page<Necesidad> necesidades = necesidadesRepository.buscar(tipo, subcategoriaId, pageable);

        return necesidades.map(necesidadesMapper::toDTO);
    }

    @Transactional
    public NecesidadesResponseDTO crear(CrearNecesidadRequestDTO requestDTO) {

        EntidadBeneficiaria entidadBeneficiaria =
                buscarEntidadBeneficiaria(requestDTO.entidadBeneficiariaId());

        SubCategoria subCategoria = obtenerSubcategoriaPorId(requestDTO.subcategoriaId());

        Necesidad necesidad =
                new Necesidad(
                        requestDTO.tipo(),
                        periodoMapper.toEntity(requestDTO.periodoNecesidad()),
                        requestDTO.descripcion(),
                        subCategoria,
                        requestDTO.cantidadSolicitada(),
                        LocalDate.now());

        Necesidad guardada = this.necesidadesRepository.guardar(necesidad);

        entidadBeneficiaria.registrarNecesidad(guardada);

        guardarEntidadBeneficiaria(entidadBeneficiaria);

        LogNegocio.info(
                log,
                "Necesidad registrada: necesidadId={}, entidadId={}, subcategoriaId={}, cantidad={}",
                guardada.getId(),
                entidadBeneficiaria.getId(),
                subCategoria.getId(),
                requestDTO.cantidadSolicitada());
        return necesidadesMapper.toDTO(guardada);
    }

    @Transactional(readOnly = true)
    public NecesidadesResponseDTO obtenerPorId(Long id) {

        Necesidad necesidad = buscarNecesidad(id);

        return necesidadesMapper.toDTO(necesidad);
    }

    // Scheduler
    @Transactional
    public void crearEtapas() {
        var nuevasEtapas =
                necesidadesRepository.buscarRecurrentes().stream()
                        .filter(Necesidad::necesitaNuevaEtapa)
                        .toList();
        nuevasEtapas.forEach(
                necesidad -> {
                    necesidad.crearNuevaEtapa();
                    necesidadesRepository.guardar(necesidad);
                });
        if (!nuevasEtapas.isEmpty())
            LogNegocio.info(log, "Etapas de necesidad creadas: cantidad={}", nuevasEtapas.size());
    }

    public void eliminarPorId(Long id) {

        Necesidad necesidad = buscarNecesidad(id);

        // Las propuestas de asignación guardan referencias a la necesidad: sin esto, la base
        // rechaza el
        // borrado y el cliente recibe un error 500 en lugar de saber por qué no puede eliminarla.
        try {
            necesidadesRepository.eliminarPorId(necesidad.getId());
            LogNegocio.info(log, "Necesidad eliminada: necesidadId={}", id);
        } catch (DataIntegrityViolationException e) {
            throw new BusinessRuleException(
                    "No se puede eliminar una necesidad que ya participó de una asignación de donaciones");
        }
    }

    @Transactional
    public NecesidadesResponseDTO actualizar(Long id, ActualizarNecesidadRequestDTO request) {
        Necesidad necesidad = buscarNecesidad(id);

        boolean hayQueInvalidar =
                request.cantidadSolicitada() != null || request.descripcion() != null;

        this.aplicarActualizacion(necesidad, request);

        necesidadesRepository.guardar(necesidad);

        if (hayQueInvalidar) {

            List<PropuestaMatchmaking> propuestasAInvalidar =
                    propuestasRepository.buscarPropuestas(EstadoPropuesta.VALIDA).stream()
                            .filter(p -> p.involucraNecesidad(necesidad))
                            .toList();

            propuestasAInvalidar.forEach(PropuestaMatchmaking::invalidar);
            propuestasRepository.guardarTodas(propuestasAInvalidar);
        }

        LogNegocio.info(
                log,
                "Necesidad actualizada: necesidadId={}, propuestasRevisadas={}",
                id,
                hayQueInvalidar);
        return necesidadesMapper.toDTO(necesidad);
    }

    // METODOS
    private SubCategoria obtenerSubcategoriaPorId(Long id) {
        return subcategoriasRepository
                .buscarPorId(id)
                .orElseThrow(
                        () -> new NotFoundException("No se encontro la subcategoria con ese id"));
    }

    private EntidadBeneficiaria buscarEntidadBeneficiaria(Long id) {
        return entidadBeneficiariaRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("No se encontro la entidad con ese id"));
    }

    private void guardarEntidadBeneficiaria(EntidadBeneficiaria entidadBeneficiaria) {
        entidadBeneficiariaRepository.guardar(entidadBeneficiaria);
    }

    private void aplicarActualizacion(Necesidad necesidad, ActualizarNecesidadRequestDTO request) {
        if (request.cantidadSolicitada() != null) {
            if (request.cantidadSolicitada() <= 0) {
                throw new BusinessRuleException("La cantidad solicitada debe ser mayor a cero");
            }
            if (necesidad.getTipo() == TipoNecesidad.EXTRAORDINARIA
                    && Double.compare(
                                    request.cantidadSolicitada(), necesidad.getCantidadSolicitada())
                            != 0) {
                throw new BusinessRuleException(
                        "No se puede modificar la cantidad de una necesidad extraordinaria. Para solicitar una cantidad diferente, creá una nueva necesidad.");
            }
            necesidad.setCantidadSolicitada(request.cantidadSolicitada());
        }
        if (request.periodo() != null) {
            if (necesidad.getTipo() == TipoNecesidad.EXTRAORDINARIA) {
                throw new BusinessRuleException(
                        "Las necesidades extraordinarias no pueden tener periodo");
            }
            necesidad.setPeriodoNecesidad(periodoMapper.toEntity(request.periodo()));
        }
        if (request.descripcion() != null) {
            necesidad.setDescripcion(request.descripcion());
        }
    }

    private Necesidad buscarNecesidad(Long id) {
        return necesidadesRepository
                .buscarPorId(id)
                .orElseThrow(() -> new NotFoundException("No se encontro la necesidad con ese id"));
    }
}
