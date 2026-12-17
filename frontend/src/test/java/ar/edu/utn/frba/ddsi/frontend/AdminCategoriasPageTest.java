package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.DonacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadesBeneficiariasRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.IncentivosRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.DonacionesEntidadService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoAdminService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoDonanteService;
import ar.edu.utn.frba.ddsi.frontend.services.SeguimientoEntidadService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.context.WebApplicationContext;

/**
 * Pantalla de administración del catálogo de categorías y subcategorías.
 *
 * <p>MockMvc no aplica el filter chain salvo que se le agregue springSecurity(), y hace falta acá:
 * las rutas del panel solo existen para ADMINISTRADOR.
 */
@SpringBootTest
class AdminCategoriasPageTest {

    @Autowired private WebApplicationContext context;

    @MockitoBean private DonacionesRestClient donaciones;
    @MockitoBean private AuthRestClient auth;
    @MockitoBean private EntidadesBeneficiariasRestClient entidadesBeneficiarias;
    @MockitoBean private EntidadRestClient entidad;
    @MockitoBean private IncentivosRestClient incentivos;
    @MockitoBean private LogisticaRestClient logistica;
    @MockitoBean private NotificacionesRestClient notificaciones;
    @MockitoBean private SeguimientoAdminService seguimientoAdmin;
    @MockitoBean private SeguimientoDonanteService seguimientoDonante;
    @MockitoBean private SeguimientoEntidadService seguimientoEntidad;
    @MockitoBean private DonacionesEntidadService donacionesEntidad;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                1L,
                                "Ana",
                                "Pérez",
                                "admin@donatrack.com",
                                RolUsuario.ADMINISTRADOR,
                                null));
        stubCatalogoVacio();
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void elAdministradorVeElFormularioDeAltaDeCategorias() throws Exception {
        mvc.perform(get("/admin/categorias"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categorias"))
                .andExpect(content().string(containsString("Nueva categoría")))
                .andExpect(content().string(containsString("Nueva subcategoría")))
                .andExpect(content().string(containsString("PERECEDERO")))
                .andExpect(content().string(containsString("KILOGRAMOS")));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void elCatalogoCargadoSeListaEnLaPantalla() throws Exception {
        when(donaciones.obtenerCategorias())
                .thenReturn(
                        List.of(
                                new CategoriaDTO(1L, "Alimentos"),
                                new CategoriaDTO(2L, "Higiene")));
        when(donaciones.obtenerSubcategorias())
                .thenReturn(
                        List.of(
                                new SubcategoriaDTO(
                                        5L, "Jabón", 2L, "Higiene", "SIMPLE", "UNIDADES")));

        mvc.perform(get("/admin/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Alimentos")))
                .andExpect(content().string(containsString("Higiene")))
                .andExpect(content().string(containsString("Jabón")))
                // El formulario de edición de la fila apunta a la ruta de la subcategoría.
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "/admin/categorias/subcategorias/5/editar")));
    }

    /**
     * Las tablas llevan la clase que style.css usa para convertirlas en tarjetas apiladas en
     * pantallas chicas. Si el hook se pierde, la tabla vuelve a pedir scroll horizontal sin que
     * nada avise, así que se verifica desde acá.
     */
    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void lasTablasDelCatalogoLlevanLaClaseQueLasVuelveTarjetasEnPantallasChicas() throws Exception {
        when(donaciones.obtenerCategorias()).thenReturn(List.of(new CategoriaDTO(1L, "Alimentos")));
        when(donaciones.obtenerSubcategorias())
                .thenReturn(
                        List.of(
                                new SubcategoriaDTO(
                                        5L, "Jabón", 2L, "Higiene", "SIMPLE", "UNIDADES")));

        mvc.perform(get("/admin/categorias"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "<table class=\"dt-table dt-catalogo-table dt-table--stack\">")));
    }

    /**
     * Los paneles van apilados a ancho completo. dt-card-grid los dejaría en columnas angostas que
     * no entran ni los formularios ni la tabla de subcategorías.
     *
     * <p>Se busca el atributo class y no el nombre suelto porque el comentario que explica el
     * cambio en el template menciona la clase que se quitó.
     */
    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void losPanelesNoUsanLaGrillaDeTarjetasDelAdmin() throws Exception {
        mvc.perform(get("/admin/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("dt-catalogo-secciones")))
                .andExpect(content().string(not(containsString("class=\"dt-card-grid"))));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void sinCatalogoLaPantallaAvisaQueNoHayNadaCargado() throws Exception {
        mvc.perform(get("/admin/categorias"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Todavía no hay categorías cargadas")))
                .andExpect(
                        content().string(containsString("Todavía no hay subcategorías cargadas")));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void altaDeCategoriaGuardaYVuelveAlCatalogo() throws Exception {
        mvc.perform(post("/admin/categorias/nueva").param("nombre", "Higiene").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categorias"))
                .andExpect(flash().attribute("mensajeExito", "Categoría creada correctamente."));

        verify(donaciones).crearCategoria("Higiene");
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void elAltaDeCategoriaSinNombreNoLlegaAlBackend() throws Exception {
        mvc.perform(post("/admin/categorias/nueva").param("nombre", "   ").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categorias"))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "El nombre de la categoría es obligatorio")));

        // La pantalla se vuelve a pintar para mostrar el error, así que sí se relee el catálogo.
        verify(donaciones, never()).crearCategoria(anyString());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void renombrarCategoriaGuardaConElIdDeLaFila() throws Exception {
        mvc.perform(post("/admin/categorias/3/editar").param("nombre", "Limpieza").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categorias"));

        verify(donaciones).actualizarCategoria(3L, "Limpieza");
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void elNombreVacioAlRenombrarVuelveALaPantallaSinLlamarAlBackend() throws Exception {
        mvc.perform(post("/admin/categorias/3/editar").param("nombre", " ").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categorias"))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "El nombre de la categoría no puede quedar vacío")));

        verify(donaciones, never()).actualizarCategoria(any(), anyString());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void altaDeSubcategoriaGuardaConSuCategoriaPadre() throws Exception {
        mvc.perform(
                        post("/admin/categorias/subcategorias/nueva")
                                .param("nombre", "Jabón")
                                .param("categoriaId", "2")
                                .param("tipo", "SIMPLE")
                                .param("unidad", "UNIDADES")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categorias"));

        verify(donaciones)
                .crearSubcategoria(
                        argThat(
                                form ->
                                        "Jabón".equals(form.getNombre())
                                                && Long.valueOf(2L).equals(form.getCategoriaId())
                                                && "SIMPLE".equals(form.getTipo())
                                                && "UNIDADES".equals(form.getUnidad())));
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void laSubcategoriaSinTipoNiUnidadNoLlegaAlBackend() throws Exception {
        mvc.perform(
                        post("/admin/categorias/subcategorias/nueva")
                                .param("nombre", "Jabón")
                                .param("categoriaId", "2")
                                .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categorias"))
                .andExpect(content().string(containsString("Elegí el tipo de bien")))
                .andExpect(content().string(containsString("Elegí la unidad de medida")));

        verify(donaciones, never()).crearSubcategoria(any());
    }

    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void editarSubcategoriaGuardaNombreTipoYUnidad() throws Exception {
        mvc.perform(
                        post("/admin/categorias/subcategorias/5/editar")
                                .param("nombre", "Jabón de manos")
                                .param("tipo", "PERECEDERO")
                                .param("unidad", "GRAMOS")
                                .with(csrf()))
                .andExpect(status().is3xxRedirection());

        verify(donaciones)
                .actualizarSubcategoria(
                        eq(5L),
                        argThat(
                                form ->
                                        "Jabón de manos".equals(form.getNombre())
                                                && "PERECEDERO".equals(form.getTipo())
                                                && "GRAMOS".equals(form.getUnidad())));
    }

    /**
     * El backend responde las reglas de catálogo con un 422 y un mensaje redactado para el usuario
     * final. La pantalla muestra ese texto, no el mensaje crudo de la excepción HTTP.
     */
    @Test
    @WithMockUser(roles = "ADMINISTRADOR")
    void unNombreRepetidoSeMuestraConElMensajeDelBackend() throws Exception {
        doThrow(backendRechaza("Ya existe una categoría con el nombre \"Alimentos\""))
                .when(donaciones)
                .crearCategoria("Alimentos");

        mvc.perform(post("/admin/categorias/nueva").param("nombre", "Alimentos").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/categorias"))
                // Thymeleaf escapa las comillas del mensaje a &quot;, por eso no se busca el texto
                // entero.
                .andExpect(
                        content().string(containsString("Ya existe una categoría con el nombre")));
    }

    @Test
    @WithMockUser(roles = "DONANTE_HUMANO")
    void unDonanteNoEntraAlPanelDelCatalogo() throws Exception {
        // Sin permisos, el usuario va a la página de acceso denegado en lugar de recibir un 403.
        mvc.perform(get("/admin/categorias"))
                .andExpect(status().is3xxRedirection())
                .andExpect(
                        result ->
                                assertTrue(
                                        result.getResponse()
                                                .getRedirectedUrl()
                                                .matches(
                                                        "/acceso-denegado\\?ref=ACC-[0-9A-F]{6}")));
    }

    /**
     * Reproduce el ErrorResponse que devuelve el GlobalExceptionHandler del servicio de donaciones.
     */
    private HttpClientErrorException backendRechaza(String mensaje) {
        String cuerpo =
                "{\"error\":\"business_rule_violation\",\"message\":\""
                        + mensaje.replace("\"", "\\\"")
                        + "\"}";
        return HttpClientErrorException.create(
                HttpStatus.UNPROCESSABLE_ENTITY,
                "Unprocessable Entity",
                HttpHeaders.EMPTY,
                cuerpo.getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8);
    }

    private void stubCatalogoVacio() {
        when(donaciones.obtenerCategorias()).thenReturn(List.of());
        when(donaciones.obtenerSubcategorias()).thenReturn(List.of());
    }
}
