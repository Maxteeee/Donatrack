package ar.edu.utn.frba.ddsi.incentivos.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.incentivos.dto.requests.CategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.requests.MisionRequestDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.CategoriaResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.dto.responses.MisionResponseDTO;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Insignia;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Mision;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.criterios.DonacionesExitosas;
import ar.edu.utn.frba.ddsi.incentivos.repositories.*;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CatalogoIncentivosServiceTest {

    @Mock private InsigniaRepository insigniaRepository;
    @Mock private MisionRepository misionRepository;
    @Mock private CategoriaRepository categoriaRepository;

    @InjectMocks private CategoriaService categoriaService;

    @InjectMocks private InsigniaService insigniaService;

    @InjectMocks private MisionService misionService;

    @Test
    void crearMision_instanciaCriterioCorrectamenteYGuarda() {
        // Arrange
        Long insigniaId = 1L;
        Insignia insignia = new Insignia("url_img", "Test Insignia");
        MisionRequestDTO dto =
                new MisionRequestDTO("Mision 1", "Desc", 5, insigniaId, "DONACIONES_EXITOSAS");

        when(insigniaRepository.findById(insigniaId)).thenReturn(Optional.of(insignia));
        when(misionRepository.save(any(Mision.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        MisionResponseDTO response = misionService.crearMision(dto);

        // Assert
        assertNotNull(response);
        assertEquals("Mision 1", response.nombre());
        assertEquals(
                "DonacionesExitosas",
                response.tipoCriterio()); // Verifica que se instanció correctamente

        ArgumentCaptor<Mision> captor = ArgumentCaptor.forClass(Mision.class);
        verify(misionRepository).save(captor.capture());
        assertTrue(captor.getValue().getCriterio() instanceof DonacionesExitosas);
    }

    @Test
    void crearMision_fallaCuandoElCriterioEsDesconocido() {
        // Arrange
        MisionRequestDTO dto = new MisionRequestDTO("M1", "D1", 10, 1L, "TIPO_FALSO");
        when(insigniaRepository.findById(1L)).thenReturn(Optional.of(new Insignia("img", "txt")));

        // Act & Assert
        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () -> misionService.crearMision(dto));

        assertTrue(exception.getMessage().contains("Tipo de criterio desconocido"));
        verify(misionRepository, never()).save(any());
    }

    @Test
    void crearCategoria_asignaCorrectamenteMisionesYSiguienteCategoria() {
        // Arrange
        Long sigCatId = 2L;
        Long misionId = 1L;
        CategoriaRequestDTO dto =
                new CategoriaRequestDTO("Intermedio", sigCatId, List.of(misionId));

        Categoria catAvanzado = new Categoria("Avanzado", null, List.of());
        Mision mision = new Mision("M", "D", 1, new Insignia("i", "t"), new DonacionesExitosas(1));

        when(categoriaRepository.findById(sigCatId)).thenReturn(Optional.of(catAvanzado));
        when(misionRepository.findById(misionId)).thenReturn(Optional.of(mision));
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));

        // Act
        CategoriaResponseDTO response = categoriaService.crearCategoria(dto);

        // Assert
        assertEquals("Intermedio", response.nombre());
        assertEquals(catAvanzado.getId(), response.siguienteCategoriaId());
        assertEquals(1, response.misiones().size());
        verify(categoriaRepository).save(any(Categoria.class));
    }

    @Test
    void obtenerInsigniaPorId_lanzaRuntimeExceptionSiNoExiste() {
        // Arrange
        when(insigniaRepository.findById(999L)).thenReturn(Optional.empty());

        // Act & Assert
        RuntimeException ex =
                assertThrows(
                        RuntimeException.class, () -> insigniaService.obtenerInsigniaPorId(999L));
        assertEquals("Insignia no encontrada", ex.getMessage());
    }
}
