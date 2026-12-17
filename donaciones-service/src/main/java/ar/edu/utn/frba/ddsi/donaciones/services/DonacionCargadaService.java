package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.common.logging.LogNegocio;
import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Donacion.DonacionCargadaMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.BienDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.DatosDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionCargada.*;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionCargada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Segmentador;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionCargadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonanteRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class DonacionCargadaService {

    private final DonacionCargadaRepository donacionCargadaRepository;
    private final Segmentador segmentador;
    private final DonacionCargadaMapper donacionCargadaMapper;
    private final DonanteRepository donantesRepository;
    private final DonacionSegmentadaRepository donacionSegmentadaRepository;
    private final SubcategoriasRepository subcategoriasRepository;
    private final IncentivosPort incentivosPort;

    public DonacionCargadaService(
            DonacionCargadaRepository donacionCargadaRepository,
            Segmentador segmentador,
            DonacionCargadaMapper donacionCargadaMapper,
            DonanteRepository donantesRepository,
            DonacionSegmentadaRepository donacionSegmentadaRepository,
            SubcategoriasRepository subcategoriasRepository,
            IncentivosPort incentivosPort) {
        this.donacionCargadaRepository = donacionCargadaRepository;
        this.segmentador = segmentador;
        this.donacionCargadaMapper = donacionCargadaMapper;
        this.donantesRepository = donantesRepository;
        this.donacionSegmentadaRepository = donacionSegmentadaRepository;
        this.subcategoriasRepository = subcategoriasRepository;
        this.incentivosPort = incentivosPort;
    }

    @Transactional
    public CrearDonacionReponseDTO crear(CrearDonacionCargadaRequestDTO request) {

        Donante donante = obtenerDonante(request.donanteId());
        donante.interactuar();

        // busca las subcategorías necesarias y las agrupa por ID
        Map<Long, SubCategoria> subCategoriasMap = new HashMap<>();
        for (int i = 0; i < request.bienes().size(); i++) {
            Long id = request.bienes().get(i).subCategoriaId();
            String campo = "bienes[" + i + "].subCategoriaId";
            subCategoriasMap.computeIfAbsent(id, clave -> obtenerSubcategoriaPorId(clave, campo));
        }

        DonacionCargada donacion = donacionCargadaMapper.toEntity(request, subCategoriasMap);
        DonacionCargada guardada = donacionCargadaRepository.guardar(donacion);
        List<DonacionSegmentada> segmentadas = segmentar(donante, guardada);
        guardarDonacionCargada(guardada);
        donante.agregarDonacion(guardada);
        guardarDonante(donante);

        segmentadas.forEach(s -> enviarDonacion(request, s));

        LogNegocio.info(
                log,
                "Donación registrada: donacionId={}, donanteId={}, segmentos={}",
                guardada.getId(),
                donante.getId(),
                segmentadas.size());
        return donacionCargadaMapper.toResponse(guardada);
    }

    public DonacionCargadaDetalleResponseDTO buscarPorId(Long id) {

        DonacionCargada donacion = obtenerDonacionCargada(id);

        return donacionCargadaMapper.toDetalleResponse(donacion);
    }

    public ActualizarDescripcionDonacionReponseDTO actualizar(
            Long id, ActualizarDescripcionDonacionRequestDTO request) {

        DonacionCargada donacion = obtenerDonacionCargada(id);

        donacion.setDescripcion(request.descripcion());

        DonacionCargada actualizada = guardarDonacionCargada(donacion);

        return donacionCargadaMapper.toResponseActualizacion(actualizada);
    }

    // METODOS
    private Donante obtenerDonante(Long donanteId) {
        return donantesRepository
                .buscarPorId(donanteId)
                .orElseThrow(
                        () ->
                                new NotFoundException(
                                        "El donante seleccionado ya no está disponible. Elegí otro",
                                        "donanteId"));
    }

    private void guardarDonante(Donante donante) {
        donantesRepository.guardar(donante);
    }

    private List<DonacionSegmentada> segmentar(Donante donante, DonacionCargada donacion) {
        List<DonacionSegmentada> segmentadas = segmentador.segmentar(donante, donacion);
        segmentadas.forEach(donacionSegmentadaRepository::guardar);
        return segmentadas;
    }

    private DonacionCargada obtenerDonacionCargada(Long donacionId) {
        return donacionCargadaRepository
                .buscarPorId(donacionId)
                .orElseThrow(
                        () ->
                                new NotFoundException(
                                        "No se encontro la donacion cargada con ese id"));
    }

    private DonacionCargada guardarDonacionCargada(DonacionCargada donacionCargada) {
        return donacionCargadaRepository.guardar(donacionCargada);
    }

    private SubCategoria obtenerSubcategoriaPorId(Long id, String campo) {
        return subcategoriasRepository
                .buscarPorId(id)
                .orElseThrow(
                        () ->
                                new NotFoundException(
                                        "La subcategoría seleccionada ya no está disponible. Elegí otra",
                                        campo));
    }

    private void enviarDonacion(CrearDonacionCargadaRequestDTO request, DonacionSegmentada s) {
        List<BienDTO> bienesDTO =
                s.getBienes().stream()
                        .map(bien -> mapearABienDTO(bien, s.getSubCategoria()))
                        .collect(Collectors.toList());

        DatosDonacionDTO datos =
                new DatosDonacionDTO(s.getId(), s.getFecha(), bienesDTO, request.donanteId());

        this.incentivosPort.enviarNuevaDonacion(request.donanteId(), datos);
    }

    private BienDTO mapearABienDTO(Bien bien, SubCategoria subCategoria) {
        String nombreCategoria =
                (subCategoria.getCategoria() != null)
                        ? subCategoria.getCategoria().getNombre()
                        : "Sin Categoría";

        return new BienDTO(
                bien.getNombre(), bien.getCantidad(), nombreCategoria, subCategoria.getNombre());
    }
}
