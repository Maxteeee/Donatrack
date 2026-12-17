package ar.edu.utn.frba.ddsi.donaciones.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.edu.utn.frba.ddsi.donaciones.Utils.mapper.Subcategorias.SubcategoriasMapper;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.ActualizarSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Subcategorias.CrearSubcategoriaRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.NotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.TipoBien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.enums.UnidadMedida;
import ar.edu.utn.frba.ddsi.donaciones.repositories.BienRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.SubcategoriasRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SubcategoriasServiceTest {

    private final SubcategoriasRepository subcategorias = mock(SubcategoriasRepository.class);
    private final CategoriasRepository categorias = mock(CategoriasRepository.class);
    private final BienRepository bienes = mock(BienRepository.class);
    private final SubcategoriasService service =
            new SubcategoriasService(subcategorias, new SubcategoriasMapper(), categorias, bienes);

    @Test
    void creaLaSubcategoriaCuandoElNombreEstaLibreEnLaCategoria() {
        when(categorias.buscarPorId(1L)).thenReturn(Optional.of(categoria("Alimentos")));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_Id("Arroz", 1L)).thenReturn(false);
        when(subcategorias.guardar(any(SubCategoria.class)))
                .thenAnswer(invocacion -> subCategoriaPersistida(invocacion.getArgument(0)));

        service.crear(
                new CrearSubcategoriaRequestDTO(
                        "Arroz", 1L, TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS));

        verify(subcategorias)
                .guardar(
                        argThat(
                                s ->
                                        s.getNombre().equals("Arroz")
                                                && s.getCategoria().getNombre().equals("Alimentos")
                                                && s.getTipoBien() == TipoBien.PERECEDERO
                                                && s.getUnidadMedida() == UnidadMedida.KILOGRAMOS));
    }

    @Test
    void rechazaUnaSubcategoriaRepetidaDentroDeLaMismaCategoria() {
        when(categorias.buscarPorId(1L)).thenReturn(Optional.of(categoria("Alimentos")));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_Id("Arroz", 1L)).thenReturn(true);

        var error =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                service.crear(
                                        new CrearSubcategoriaRequestDTO(
                                                "Arroz",
                                                1L,
                                                TipoBien.PERECEDERO,
                                                UnidadMedida.KILOGRAMOS)));

        assertTrue(error.getMessage().contains("Ya existe una subcategoría"));
        verify(subcategorias, never()).guardar(any());
    }

    @Test
    void unaSubcategoriaRepetidaEnOtraCategoriaSiSePuedeCrear() {
        Categoria ropa = new Categoria("Ropa");
        ropa.setId(2L);
        when(categorias.buscarPorId(2L)).thenReturn(Optional.of(ropa));
        // La comprobación es contra la categoría destino, que en este caso no tiene "Arroz".
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_Id("Arroz", 2L)).thenReturn(false);
        when(subcategorias.guardar(any(SubCategoria.class)))
                .thenAnswer(invocacion -> subCategoriaPersistida(invocacion.getArgument(0)));

        assertDoesNotThrow(
                () ->
                        service.crear(
                                new CrearSubcategoriaRequestDTO(
                                        "Arroz", 2L, TipoBien.SIMPLE, UnidadMedida.UNIDADES)));
        verify(subcategorias).guardar(any());
    }

    @Test
    void unaCategoriaPadreInexistenteSigueSiendoNoEncontrada() {
        when(categorias.buscarPorId(9L)).thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () ->
                        service.crear(
                                new CrearSubcategoriaRequestDTO(
                                        "Arroz", 9L, TipoBien.SIMPLE, UnidadMedida.UNIDADES)));
    }

    @Test
    void actualizaNombreYUnidadCuandoNoCambiaElTipo() {
        SubCategoria subcategoria =
                subcategoria("Arroz", TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);
        when(subcategorias.buscarPorId(3L)).thenReturn(Optional.of(subcategoria));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_IdAndIdNot("Arroz", 1L, 3L))
                .thenReturn(false);
        when(subcategorias.guardar(subcategoria)).thenReturn(subcategoria);

        service.actualizar(
                3L,
                new ActualizarSubcategoriaRequestDTO(
                        "Arroz blanco", TipoBien.PERECEDERO, UnidadMedida.GRAMOS));

        assertEquals("Arroz blanco", subcategoria.getNombre());
        assertEquals(UnidadMedida.GRAMOS, subcategoria.getUnidadMedida());
        assertEquals(TipoBien.PERECEDERO, subcategoria.getTipoBien());
        // No se consulta el repositorio de bienes: el tipo no cambió.
        verify(bienes, never()).contarPorSubcategoria(any());
    }

    @Test
    void cambiaElTipoDeBienCuandoLaSubcategoriaTodaviaNoTieneBienes() {
        SubCategoria subcategoria = subcategoria("Jabón", TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        when(subcategorias.buscarPorId(3L)).thenReturn(Optional.of(subcategoria));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_IdAndIdNot("Jabón", 1L, 3L))
                .thenReturn(false);
        when(bienes.contarPorSubcategoria(3L)).thenReturn(0L);
        when(subcategorias.guardar(subcategoria)).thenReturn(subcategoria);

        service.actualizar(
                3L,
                new ActualizarSubcategoriaRequestDTO(
                        "Jabón", TipoBien.PERECEDERO, UnidadMedida.UNIDADES));

        assertEquals(TipoBien.PERECEDERO, subcategoria.getTipoBien());
    }

    @Test
    void noCambiaElTipoDeBienSiLaSubcategoriaYaTieneBienesCargados() {
        SubCategoria subcategoria = subcategoria("Jabón", TipoBien.SIMPLE, UnidadMedida.UNIDADES);
        when(subcategorias.buscarPorId(3L)).thenReturn(Optional.of(subcategoria));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_IdAndIdNot("Jabón", 1L, 3L))
                .thenReturn(false);
        when(bienes.contarPorSubcategoria(3L)).thenReturn(7L);

        var error =
                assertThrows(
                        BusinessRuleException.class,
                        () ->
                                service.actualizar(
                                        3L,
                                        new ActualizarSubcategoriaRequestDTO(
                                                "Jabón",
                                                TipoBien.PERECEDERO,
                                                UnidadMedida.UNIDADES)));

        assertTrue(error.getMessage().contains("ya tiene bienes cargados"));
        assertEquals(
                TipoBien.SIMPLE,
                subcategoria.getTipoBien(),
                "ningún atributo debe cambiar cuando se rechaza la operación");
        assertEquals("Jabón", subcategoria.getNombre());
        verify(subcategorias, never()).guardar(any());
    }

    @Test
    void noDejaRenombrarAUnaSubcategoriaRepetidaEnLaMismaCategoria() {
        SubCategoria subcategoria =
                subcategoria("Arroz", TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS);
        when(subcategorias.buscarPorId(3L)).thenReturn(Optional.of(subcategoria));
        when(subcategorias.existsByNombreIgnoreCaseAndCategoria_IdAndIdNot("Leche", 1L, 3L))
                .thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () ->
                        service.actualizar(
                                3L,
                                new ActualizarSubcategoriaRequestDTO(
                                        "Leche", TipoBien.PERECEDERO, UnidadMedida.KILOGRAMOS)));

        assertEquals("Arroz", subcategoria.getNombre());
        verify(subcategorias, never()).guardar(any());
    }

    @Test
    void unaSubcategoriaInexistenteAlEditarSigueSiendoNoEncontrada() {
        when(subcategorias.buscarPorId(9L)).thenReturn(Optional.empty());

        assertThrows(
                NotFoundException.class,
                () ->
                        service.actualizar(
                                9L,
                                new ActualizarSubcategoriaRequestDTO(
                                        "Arroz", TipoBien.SIMPLE, UnidadMedida.UNIDADES)));
    }

    private Categoria categoria(String nombre) {
        Categoria categoria = new Categoria(nombre);
        categoria.setId(1L);
        return categoria;
    }

    private SubCategoria subcategoria(String nombre, TipoBien tipo, UnidadMedida unidad) {
        SubCategoria subcategoria = new SubCategoria(nombre, categoria("Alimentos"), tipo, unidad);
        subcategoria.setId(3L);
        return subcategoria;
    }

    /**
     * Devuelve la entidad con id, como hace el repositorio cuando la hypotetica de JPA la persiste.
     */
    private SubCategoria subCategoriaPersistida(SubCategoria nueva) {
        SubCategoria persistida =
                new SubCategoria(
                        nueva.getNombre(),
                        nueva.getCategoria(),
                        nueva.getTipoBien(),
                        nueva.getUnidadMedida());
        persistida.setId(50L);
        return persistida;
    }
}
