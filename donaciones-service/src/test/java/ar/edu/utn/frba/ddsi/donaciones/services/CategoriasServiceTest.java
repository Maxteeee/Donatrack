package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Categorias.CategoriasMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.ActualizarCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Categorias.CrearCategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriasRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CategoriasServiceTest {

    private final CategoriasRepository categorias = mock(CategoriasRepository.class);
    private final CategoriasService service =
            new CategoriasService(categorias, new CategoriasMapper());

    @Test
    void creaLaCategoriaCuandoElNombreNoExiste() {
        when(categorias.existsByNombreIgnoreCase("Higiene")).thenReturn(false);
        when(categorias.guardar(any(Categoria.class)))
                .thenAnswer(invocacion -> categoriaPersistida(invocacion.getArgument(0)));

        service.crear(new CrearCategoriaRequestDTO("Higiene"));

        verify(categorias).guardar(argThat(c -> c.getNombre().equals("Higiene")));
    }

    @Test
    void rechazaUnaCategoriaConNombreRepetido() {
        when(categorias.existsByNombreIgnoreCase("Higiene")).thenReturn(true);

        var error =
                assertThrows(
                        BusinessRuleException.class,
                        () -> service.crear(new CrearCategoriaRequestDTO("Higiene")));

        assertTrue(error.getMessage().contains("Ya existe una categoría"));
        verify(categorias, never()).guardar(any());
    }

    @Test
    void elNombreRepetidoSeBuscaYaSinEspaciosSobrantes() {
        when(categorias.existsByNombreIgnoreCase("HIGENE")).thenReturn(true);

        var error =
                assertThrows(
                        BusinessRuleException.class,
                        () -> service.crear(new CrearCategoriaRequestDTO(" HIGENE ")));

        assertTrue(
                error.getMessage().contains("HIGENE"),
                "el mensaje muestra el nombre ya normalizado");
        verify(categorias).existsByNombreIgnoreCase("HIGENE");
    }

    @Test
    void renombraLaCategoriaCuandoElNombreEstaLibre() {
        Categoria categoria = new Categoria("Higiene");
        when(categorias.buscarPorId(3L)).thenReturn(Optional.of(categoria));
        when(categorias.existsByNombreIgnoreCaseAndIdNot("Limpieza", 3L)).thenReturn(false);
        when(categorias.guardar(categoria)).thenReturn(categoria);

        service.actualizar(3L, new ActualizarCategoriaRequestDTO("Limpieza"));

        assertEquals("Limpieza", categoria.getNombre());
    }

    @Test
    void renombrarLaCategoriaASuMismoNombreNoSeConsideraRepeticion() {
        Categoria categoria = new Categoria("Higiene");
        when(categorias.buscarPorId(3L)).thenReturn(Optional.of(categoria));
        when(categorias.existsByNombreIgnoreCaseAndIdNot("Higiene", 3L)).thenReturn(false);
        when(categorias.guardar(categoria)).thenReturn(categoria);

        service.actualizar(3L, new ActualizarCategoriaRequestDTO(" Higiene "));

        assertEquals("Higiene", categoria.getNombre());
    }

    @Test
    void rechazaRenombrarAUnaCategoriaQueYaExiste() {
        Categoria categoria = new Categoria("Higiene");
        when(categorias.buscarPorId(3L)).thenReturn(Optional.of(categoria));
        when(categorias.existsByNombreIgnoreCaseAndIdNot("Ropa", 3L)).thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> service.actualizar(3L, new ActualizarCategoriaRequestDTO("Ropa")));

        assertEquals("Higiene", categoria.getNombre(), "el nombre no debe haber cambiado");
        verify(categorias, never()).guardar(any());
    }

    @Test
    void unaCategoriaInexistenteAlRenombrarSigueSiendoNoEncontrada() {
        when(categorias.buscarPorId(9L)).thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () -> service.actualizar(9L, new ActualizarCategoriaRequestDTO("Higiene")));
    }

    @Test
    void noDejaRenombrarAUnNombreVacio() {
        Categoria categoria = new Categoria("Higiene");
        when(categorias.buscarPorId(3L)).thenReturn(Optional.of(categoria));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.actualizar(3L, new ActualizarCategoriaRequestDTO("   ")));
    }

    private Categoria categoriaPersistida(Categoria nueva) {
        Categoria persistida = new Categoria(nueva.getNombre());
        persistida.setId(99L);
        return persistida;
    }
}
