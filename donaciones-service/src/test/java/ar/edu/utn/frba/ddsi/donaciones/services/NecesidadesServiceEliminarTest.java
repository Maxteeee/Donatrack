package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.repositories.NecesidadesRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

class NecesidadesServiceEliminarTest {
    private final NecesidadesRepository necesidades = mock(NecesidadesRepository.class);
    private final NecesidadesService service =
            new NecesidadesService(null, null, null, necesidades, null, null);

    @Test
    void eliminaLaNecesidadCuandoNadaLaReferencia() {
        necesidadExistente(7L);

        service.eliminarPorId(7L);

        verify(necesidades).eliminarPorId(7L);
    }

    @Test
    void siYaParticipoDeUnaAsignacionInformaLaReglaEnLugarDeFallarConUnErrorInterno() {
        necesidadExistente(7L);
        doThrow(new DataIntegrityViolationException("FK elemento_ranking"))
                .when(necesidades)
                .eliminarPorId(7L);

        var error = assertThrows(BusinessRuleException.class, () -> service.eliminarPorId(7L));

        assertTrue(error.getMessage().contains("ya participó de una asignación"));
    }

    @Test
    void necesidadInexistenteSigueSiendoNoEncontrada() {
        when(necesidades.buscarPorId(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.eliminarPorId(9L));
        verify(necesidades, never()).eliminarPorId(any());
    }

    private void necesidadExistente(Long id) {
        Necesidad necesidad = mock(Necesidad.class);
        when(necesidad.getId()).thenReturn(id);
        when(necesidades.buscarPorId(id)).thenReturn(Optional.of(necesidad));
    }
}
