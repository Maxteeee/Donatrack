package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Donacion.DonacionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Mision.ProgresoMisionMapper;
import ar.edu.utn.frba.ddsi.incentivos.Utils.mapper.Perfil.PerfilMapper;
import ar.edu.utn.frba.ddsi.incentivos.dto.BienDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.ConfirmarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.PerfilRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.RegistrarDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.*;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilAlreadyExistsException;
import ar.edu.utn.frba.ddsi.incentivos.exceptions.PerfilNotFoundException;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.*;
import ar.edu.utn.frba.ddsi.incentivos.repositories.MisionRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import ar.edu.utn.frba.ddsi.incentivos.services.ports.NotificacionesPort;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PerfilServiceTest {

    @Mock private PerfilRepository perfilMemoryRepository;
    @Mock private MisionRepository misionRepository;
    @Mock private ProgresoMisionMapper progresoMisionMapper;
    @Mock private PerfilMapper perfilMapper;
    @Mock private DonacionMapper donacionMapper;
    @Mock private CategoriaService categoriaService;
    @Mock private NotificacionesPort notificacionesPort;
    @Mock private DifusorDeHitosService difusorDeHitosService;

    @InjectMocks private PerfilService perfilService;

    // -------------------------------------------------------------------------
    // crearPerfil()
    // -------------------------------------------------------------------------

    @Test
    void crearPerfil_cuandoNoExiste_guardaYRetornaDTO() {
        Long donanteId = 999L;
        PerfilRequestDTO request = new PerfilRequestDTO(donanteId, "Ana");
        Categoria categoriaMock = mock(Categoria.class);
        Mision misionMock = mock(Mision.class);
        PerfilResponseDTO dtoEsperado = mock(PerfilResponseDTO.class);

        when(perfilMemoryRepository.findByDonanteId(donanteId)).thenReturn(Optional.empty());
        when(categoriaService.obtenerPrimerCategoria()).thenReturn(categoriaMock);
        when(categoriaMock.obtenerSiguienteMision(null)).thenReturn(misionMock);
        when(perfilMapper.toResponseDTO(any(Perfil.class))).thenReturn(dtoEsperado);

        PerfilResponseDTO resultado = perfilService.crearPerfil(request);

        verify(perfilMemoryRepository).save(any(Perfil.class));
        assertEquals(dtoEsperado, resultado);
    }

    @Test
    void crearPerfil_cuandoYaExiste_lanzaExcepcion() {
        Long donanteId = 888L;
        PerfilRequestDTO request = new PerfilRequestDTO(donanteId, "Ana");

        when(perfilMemoryRepository.findByDonanteId(donanteId))
                .thenReturn(Optional.of(mock(Perfil.class)));

        assertThrows(PerfilAlreadyExistsException.class, () -> perfilService.crearPerfil(request));
        verify(perfilMemoryRepository, never()).save(any());
    }

    // -------------------------------------------------------------------------
    // obtenerPerfil()
    // -------------------------------------------------------------------------

    @Test
    void obtenerPerfil_cuandoExiste_retornaDTO() {
        Long id = 123L;
        Perfil perfilMock = mock(Perfil.class);
        PerfilResponseDTO dtoEsperado = mock(PerfilResponseDTO.class);

        when(perfilMemoryRepository.findByDonanteId(id)).thenReturn(Optional.of(perfilMock));
        when(perfilMapper.toResponseDTO(perfilMock)).thenReturn(dtoEsperado);

        PerfilResponseDTO resultado = perfilService.obtenerPerfil(id);

        assertEquals(dtoEsperado, resultado);
    }

    @Test
    void obtenerPerfil_cuandoNoExiste_lanzaExcepcion() {
        when(perfilMemoryRepository.findByDonanteId(999L)).thenReturn(Optional.empty());
        assertThrows(PerfilNotFoundException.class, () -> perfilService.obtenerPerfil(999L));
    }

    // -------------------------------------------------------------------------
    // registrar()
    // -------------------------------------------------------------------------

    @Test
    void registrar_cuandoPerfilExiste_registraYGuarda() {
        Long perfilId = 123L;
        Perfil perfilMock = mock(Perfil.class);
        Donacion donacionMock = mock(Donacion.class);
        Categoria categoriaMock = mock(Categoria.class);

        List<BienDTO> bienes = List.of(new BienDTO("Zapatillas", 2, "Calzado", "Deportivo"));
        RegistrarDonacionRequestDTO request =
                new RegistrarDonacionRequestDTO(1L, LocalDate.now(), bienes, 123L);

        when(perfilMemoryRepository.findByDonanteId(perfilId)).thenReturn(Optional.of(perfilMock));
        when(donacionMapper.toEntity(request)).thenReturn(donacionMock);
        when(perfilMock.getCategoria()).thenReturn(categoriaMock);
        when(categoriaMock.getNombre()).thenReturn("Bronce"); // SOLUCIÓN AQUÍ
        when(perfilMock.getMisionesCompletadas()).thenReturn(Collections.emptyList());
        when(perfilMock.getMisionEnDesarrollo()).thenReturn(null); // Sin misión activa

        perfilService.registrar(perfilId, request);

        verify(perfilMock).registrar(donacionMock);
        verify(perfilMemoryRepository).save(perfilMock);
    }

    @Test
    void registrar_cuandoHayMisionEnDesarrolloYSeCompleta_completaMisionYIncrementaContador() {
        Long perfilId = 123L;
        Perfil perfilMock = mock(Perfil.class);
        Donacion donacionMock = mock(Donacion.class);
        ProgresoMision misionEnDesarrolloMock = mock(ProgresoMision.class);
        Categoria categoriaMock = mock(Categoria.class);
        MetricaMensual metricaMock = mock(MetricaMensual.class);

        RegistrarDonacionRequestDTO request =
                new RegistrarDonacionRequestDTO(
                        1L,
                        LocalDate.now(),
                        List.of(new BienDTO("Remera", 3, "Ropa", "Indumentaria")),
                        1L);

        when(perfilMemoryRepository.findByDonanteId(perfilId)).thenReturn(Optional.of(perfilMock));
        when(donacionMapper.toEntity(request)).thenReturn(donacionMock);

        when(perfilMock.getCategoria()).thenReturn(categoriaMock);
        when(categoriaMock.getNombre()).thenReturn("Bronce");

        when(perfilMock.getMisionEnDesarrollo()).thenReturn(misionEnDesarrolloMock);
        when(perfilMock.getMetricaPeriodoActual()).thenReturn(metricaMock);
        when(perfilMock.getNombre()).thenReturn("Juan");
        when(perfilMock.getDonanteId()).thenReturn(perfilId);

        when(donacionMock.getIdDonacionExterno()).thenReturn(1L);
        when(donacionMock.getFecha()).thenReturn(LocalDate.now());
        when(donacionMock.totalBienes()).thenReturn(3.0);
        when(donacionMock.categorias()).thenReturn(List.of("Ropa"));

        when(misionEnDesarrolloMock.progresar(any(EventoIncentivo.class))).thenReturn(true);

        Mision misionMock = mock(Mision.class);
        Insignia insigniaMock = mock(Insignia.class);

        when(misionEnDesarrolloMock.getMision()).thenReturn(misionMock);

        when(misionMock.getNombre()).thenReturn("Mision Test");
        when(misionMock.getInsignia()).thenReturn(insigniaMock);
        when(insigniaMock.getTextoDescriptivo()).thenReturn("Insignia de prueba");

        ProgresoMision progresoCompletado = mock(ProgresoMision.class);
        when(progresoCompletado.getMision()).thenReturn(misionMock);

        when(perfilMock.getMisionesCompletadas())
                .thenReturn(Collections.emptyList())
                .thenReturn(List.of(progresoCompletado));

        perfilService.registrar(perfilId, request);

        verify(perfilMock).avanzarMision(misionMock);
        verify(metricaMock).incrementarMisiones();
        verify(perfilMemoryRepository).save(perfilMock);
        verify(difusorDeHitosService).notificarHitoAlcanzado(any(HitoAlcanzado.class));
    }

    @Test
    void registrar_cuandoPerfilNoExiste_lanzaExcepcion() {
        when(perfilMemoryRepository.findByDonanteId(999L)).thenReturn(Optional.empty());
        assertThrows(
                PerfilNotFoundException.class,
                () -> perfilService.registrar(999L, mock(RegistrarDonacionRequestDTO.class)));
        verify(perfilMemoryRepository, never()).save(any());
    }

    // -------------------------------------------------------------------------
    // confirmar()
    // -------------------------------------------------------------------------

    @Test
    void confirmar_cuandoPerfilExiste_confirmaYGuarda() {
        Long perfilId = 123L;
        Perfil perfilMock = mock(Perfil.class);
        Categoria categoriaMock = mock(Categoria.class);

        ConfirmarDonacionRequestDTO request =
                new ConfirmarDonacionRequestDTO(1L, LocalDate.now(), 1L);

        when(perfilMemoryRepository.findByDonanteId(perfilId)).thenReturn(Optional.of(perfilMock));
        when(perfilMock.getCategoria()).thenReturn(categoriaMock);
        when(categoriaMock.getNombre()).thenReturn("Bronce"); // SOLUCIÓN AQUÍ
        when(perfilMock.getMisionesCompletadas()).thenReturn(Collections.emptyList());

        perfilService.confirmar(perfilId, request);

        verify(perfilMock).confirmar(request.donacionId(), request.entidadId(), request.fecha());
        verify(perfilMemoryRepository).save(perfilMock);
    }

    @Test
    void confirmar_cuandoPerfilNoExiste_lanzaExcepcion() {
        when(perfilMemoryRepository.findByDonanteId(999L)).thenReturn(Optional.empty());
        assertThrows(
                PerfilNotFoundException.class,
                () -> perfilService.confirmar(999L, mock(ConfirmarDonacionRequestDTO.class)));
        verify(perfilMemoryRepository, never()).save(any());
    }

    @Test
    void confirmar_cuandoCategoriaAsciende_enviaNotificacion() {
        Long perfilId = 123L;
        Perfil perfilMock = mock(Perfil.class);
        Categoria categoriaAnterior = mock(Categoria.class);
        Categoria categoriaNueva = mock(Categoria.class);

        ConfirmarDonacionRequestDTO request =
                new ConfirmarDonacionRequestDTO(1L, LocalDate.now(), 1L);

        when(perfilMemoryRepository.findByDonanteId(perfilId)).thenReturn(Optional.of(perfilMock));
        when(perfilMock.getMisionesCompletadas()).thenReturn(Collections.emptyList());

        when(perfilMock.getCategoria()).thenReturn(categoriaAnterior).thenReturn(categoriaNueva);

        when(categoriaAnterior.getNombre()).thenReturn("Bronce");
        when(categoriaNueva.getNombre()).thenReturn("Plata");
        when(perfilMock.getNombre()).thenReturn("Juan");

        perfilService.confirmar(perfilId, request);

        verify(notificacionesPort)
                .enviarNotificacion(
                        eq(perfilMock),
                        argThat(
                                aviso ->
                                        aviso.tipo()
                                                        == ar.edu.utn.frba.ddsi.incentivos.models
                                                                .entities.enums.TipoNotificacion
                                                                .CAMBIO_CATEGORIA
                                                && aviso.titulo() != null
                                                && aviso.fechaEmision() != null
                                                && aviso.mensaje().contains("Plata")));
    }

    // -------------------------------------------------------------------------
    // obtenerMetricasAcumuladas()
    // -------------------------------------------------------------------------

    @Test
    void obtenerMetricasAcumuladas_devuelveValoresCorrectos() {
        Long id = 123L;
        Perfil perfilMock = mock(Perfil.class);

        when(perfilMemoryRepository.findByDonanteId(id)).thenReturn(Optional.of(perfilMock));
        when(perfilMock.getTotalDonaciones()).thenReturn(5);
        when(perfilMock.getTotalDonacionesExitosas()).thenReturn(3);
        when(perfilMock.getTotalBienesDonados()).thenReturn(20.0);
        when(perfilMock.getCantidadOrganizacionesAyudadas()).thenReturn(2);

        MetricasAcumuladasResponseDTO resultado = perfilService.obtenerMetricasAcumuladas(id);

        assertEquals(5, resultado.totalDonaciones());
        assertEquals(3, resultado.totalDonacionesExitosas());
        assertEquals(20.0, resultado.totalBienesDonados());
        assertEquals(2, resultado.cantidadOrganizacionesAyudadas());
    }

    @Test
    void obtenerMetricasAcumuladas_cuandoNoExiste_lanzaExcepcion() {
        when(perfilMemoryRepository.findByDonanteId(999L)).thenReturn(Optional.empty());
        assertThrows(
                PerfilNotFoundException.class, () -> perfilService.obtenerMetricasAcumuladas(999L));
    }

    // -------------------------------------------------------------------------
    // obtenerMetricasActuales()
    // -------------------------------------------------------------------------

    @Test
    void obtenerMetricasActuales_devuelveMetricasPeriodoActual() {
        Long id = 123L;
        Perfil perfilMock = mock(Perfil.class);
        MetricaMensual metricaMock = mock(MetricaMensual.class);

        when(perfilMemoryRepository.findByDonanteId(id)).thenReturn(Optional.of(perfilMock));
        when(perfilMock.getMetricaPeriodoActual()).thenReturn(metricaMock);
        when(metricaMock.getPeriodo()).thenReturn(YearMonth.now());
        when(metricaMock.cantidadDonaciones()).thenReturn(2);
        when(metricaMock.cantidadDonacionesExitosas()).thenReturn(1);
        when(metricaMock.totalBienes()).thenReturn(8.0);
        when(metricaMock.cantidadOrganizacionesAyudadas()).thenReturn(1);
        when(metricaMock.getCantidadMisiones()).thenReturn(0);

        MetricasMensualesResponseDTO resultado = perfilService.obtenerMetricasActuales(id);

        assertEquals(YearMonth.now(), resultado.periodo());
        assertEquals(2, resultado.cantidadDonaciones());
        assertEquals(1, resultado.cantidadDonacionesExitosas());
        assertEquals(8.0, resultado.totalBienes());
        assertEquals(1, resultado.cantidadOrganizacionesAyudadas());
    }
}
