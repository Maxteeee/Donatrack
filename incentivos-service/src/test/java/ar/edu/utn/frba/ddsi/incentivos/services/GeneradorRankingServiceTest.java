package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.dto.UsuarioRankingDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionesCompletadasRankingResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Perfil;
import ar.edu.utn.frba.ddsi.incentivos.repositories.HistorialRankingRepository;
import ar.edu.utn.frba.ddsi.incentivos.repositories.PerfilRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeneradorRankingServiceTest {

    @Mock private HistorialRankingRepository historialRankingRepository;
    @Mock private PerfilRepository perfilRepository;
    @Mock private PerfilService perfilService;

    @InjectMocks private GeneradorRankingService generadorRankingService;

    @Test
    void ejecutarCierreDelMes_cuandoSeLlama_entoncesObtieneMetricasDePerfilService() {
        // Arrange
        List<MisionesCompletadasRankingResponseDTO> metricasMock =
                List.of(
                        new MisionesCompletadasRankingResponseDTO(1L, "Juan Perez", 5),
                        new MisionesCompletadasRankingResponseDTO(2L, "Maria Lopez", 3));
        when(perfilService.obtenerCantidadMisionesCompletadasDelPeriodoDeCadaPerfil())
                .thenReturn(metricasMock);

        // Act
        List<MisionesCompletadasRankingResponseDTO> resultado =
                generadorRankingService.ejecutarCierreDelMes();

        // Assert
        assertEquals(metricasMock, resultado);
        verify(perfilService).obtenerCantidadMisionesCompletadasDelPeriodoDeCadaPerfil();
    }

    @Test
    void persistirRankingMensual_cuandoSeRecibeRanking_entoncesGuardaEnHistorial() {
        // Arrange
        Perfil perfil1 = mock(Perfil.class);
        when(perfil1.getId()).thenReturn(1L);
        Perfil perfil2 = mock(Perfil.class);

        when(perfilRepository.findById(1L)).thenReturn(Optional.of(perfil1));
        when(perfilRepository.findById(2L)).thenReturn(Optional.of(perfil2));

        List<UsuarioRankingDTO> rankingProcesado =
                List.of(
                        new UsuarioRankingDTO(1, 1L, "Juan Perez", 5),
                        new UsuarioRankingDTO(2, 2L, "Maria Lopez", 3));
        LocalDate hoy = LocalDate.now();
        YearMonth periodo = YearMonth.now();

        // Act
        generadorRankingService.persistirRankingMensual(rankingProcesado, hoy, periodo);

        // Assert
        verify(historialRankingRepository)
                .save(
                        argThat(
                                ranking ->
                                        ranking.getPeriodo().equals(periodo)
                                                && ranking.getFechaGeneracion().equals(hoy)
                                                && ranking.getPosicionesDelRanking().size() == 2
                                                && ranking.getPosicionesDelRanking()
                                                        .get(0)
                                                        .getPerfil()
                                                        .getId()
                                                        .equals(1L)
                                                && ranking.getPosicionesDelRanking()
                                                                .get(0)
                                                                .getPuesto()
                                                        == 1));
    }
}
