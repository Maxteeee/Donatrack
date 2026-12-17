package ar.edu.utn.frba.ddsi.frontend;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import ar.edu.utn.frba.ddsi.frontend.integration.AuthRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.EntregasEntidadRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.NotificacionesRestClient;
import ar.edu.utn.frba.ddsi.frontend.integration.SeguimientoRestClient;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaEntidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NecesidadFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.NotificacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaOpcionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.UsuarioDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.frontend.services.AlmacenFotosEntrega;
import ar.edu.utn.frba.ddsi.frontend.services.PerfilActualService;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

/**
 * Las cuatro pantallas del portal de entidad beneficiaria, renderizadas contra clientes simulados.
 */
@SpringBootTest
class EntidadBeneficiariaPortalPageTest {
    private static final Long ENTIDAD = 3L;

    @Autowired WebApplicationContext context;
    @MockitoBean AuthRestClient auth;
    @MockitoBean EntidadRestClient entidadClient;
    @MockitoBean EntregasEntidadRestClient entregasClient;
    @MockitoBean NotificacionesRestClient notificacionesClient;
    @MockitoBean SeguimientoRestClient seguimientoClient;
    @MockitoBean AlmacenFotosEntrega almacenFotos;
    @MockitoBean PerfilActualService perfilActualService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
        when(auth.obtenerUsuarioActual())
                .thenReturn(
                        new UsuarioDTO(
                                ENTIDAD,
                                "Comedor",
                                "Sur",
                                "comedor@example.com",
                                RolUsuario.REPRESENTANTE_ENTIDAD_BENEFICIARIA,
                                null));
        // El id de la cuenta no es el id de la entidad: el perfil se resuelve aparte.
        when(perfilActualService.entidadActualId()).thenReturn(Optional.of(ENTIDAD));
        when(entidadClient.obtenerSubcategorias())
                .thenReturn(
                        List.of(
                                new SubcategoriaOpcionDTO(7L, "Arroz", "Alimentos", "kg"),
                                new SubcategoriaOpcionDTO(9L, "Jabón", "Higiene", "unidades")));
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        11L,
                                        "Alimentos",
                                        "Arroz",
                                        "kg",
                                        "RECURRENTE",
                                        "Arroz para el comedor",
                                        50,
                                        12.5,
                                        "01/09/2026",
                                        false,
                                        "Cada mes",
                                        20,
                                        50,
                                        LocalDate.of(2026, 9, 1),
                                        LocalDate.of(2026, 10, 1)),
                                new NecesidadDTO(
                                        10L,
                                        "Higiene",
                                        "Jabón",
                                        "unidades",
                                        "EXTRAORDINARIA",
                                        "Jabón tras la inundación",
                                        30,
                                        30,
                                        "15/08/2026",
                                        true,
                                        null,
                                        30,
                                        30,
                                        LocalDate.of(2026, 8, 15),
                                        null)));
    }

    // ── Necesidades ──

    @Test
    void necesidadesSeparaRecurrentesDeExtraordinariasYOfreceElCatalogoReal() throws Exception {
        String html =
                mvc.perform(get("/entidad-beneficiaria/necesidades"))
                        .andExpect(status().isOk())
                        .andExpect(content().string(containsString("Arroz para el comedor")))
                        .andExpect(content().string(containsString("12,5 de 50 kg")))
                        .andExpect(content().string(containsString("Cada mes")))
                        .andExpect(content().string(containsString("Satisfecha")))
                        .andExpect(
                                content().string(containsString("<optgroup label=\"Alimentos\">")))
                        .andExpect(content().string(containsString("Arroz (kg)")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/necesidades/11/editar\"")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/necesidades/10/eliminar\"")))
                        .andExpect(content().string(not(containsString("Registrar donante"))))
                        .andExpect(content().string(not(containsString("Mobiliario escolar"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertTrue(
                html.indexOf("titulo-recurrentes")
                        < html.indexOf("eb-card__desc\">Arroz para el comedor"));
        assertTrue(
                html.indexOf("eb-card__desc\">Arroz para el comedor")
                        < html.indexOf("titulo-extraordinarias"));
        assertTrue(
                html.indexOf("titulo-extraordinarias") < html.indexOf("Jabón tras la inundación"));
        verify(entidadClient).obtenerNecesidades(ENTIDAD);
    }

    @Test
    void recepcionParcialMuestraFaltanteDelObjetivoActualYMantieneLaNecesidadAbierta()
            throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        11L,
                                        "Muebles",
                                        "Sillas",
                                        "unidades",
                                        "RECURRENTE",
                                        "Sillas",
                                        50,
                                        6,
                                        "01/09/2026",
                                        false,
                                        "Cada semana",
                                        6,
                                        30,
                                        LocalDate.of(2026, 9, 1),
                                        LocalDate.of(2026, 9, 8))));
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("6 de 30 unidades")))
                .andExpect(content().string(containsString("Faltan:")))
                .andExpect(content().string(containsString("24 unidades")))
                .andExpect(content().string(containsString("En proceso")))
                .andExpect(content().string(not(containsString("Satisfecha"))))
                .andExpect(content().string(not(containsString("44 unidades"))));
    }

    @Test
    void suficientesAsignacionesMuestranAvisoYEnlaceSinAdelantarLaRenovacion() throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        11L,
                                        "Alimentos",
                                        "Arroz",
                                        "kg",
                                        "RECURRENTE",
                                        "Arroz semanal",
                                        3,
                                        0,
                                        "01/09/2026",
                                        false,
                                        "Cada semana",
                                        2,
                                        2,
                                        LocalDate.of(2026, 9, 15),
                                        LocalDate.of(2026, 9, 22))));
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Pendiente de recepción")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Ya se asignaron donaciones para cubrir esta necesidad.")))
                .andExpect(content().string(containsString("Aún falta confirmar su recepción.")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "href=\"/entidad-beneficiaria/donaciones-asignadas\"")))
                .andExpect(content().string(containsString("Ver estado de las donaciones")))
                .andExpect(content().string(containsString("0 de 2 kg")))
                .andExpect(content().string(containsString("15/09/2026")))
                .andExpect(content().string(containsString("Próxima renovación prevista:")))
                .andExpect(content().string(containsString("22/09/2026")))
                .andExpect(content().string(containsString("3 kg")))
                .andExpect(content().string(not(containsString("comprometid"))))
                .andExpect(content().string(not(containsString("están por ser enviadas"))));
    }

    @Test
    void extraordinariaCompletadaNoMuestraAvisosDeRecepcionNiRenovacion() throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        10L,
                                        "Higiene",
                                        "Jabón",
                                        "unidades",
                                        "EXTRAORDINARIA",
                                        "Jabón",
                                        2,
                                        3,
                                        "01/09/2026",
                                        true,
                                        null,
                                        3,
                                        2,
                                        LocalDate.of(2026, 9, 1),
                                        null)));
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Satisfecha")))
                .andExpect(content().string(containsString("3 de 2 unidades")))
                .andExpect(content().string(containsString("Faltan:")))
                .andExpect(content().string(containsString("0 unidades")))
                .andExpect(content().string(not(containsString("-1 unidades"))))
                .andExpect(content().string(not(containsString("Ya se asignaron donaciones"))))
                .andExpect(content().string(not(containsString("Próxima renovación prevista:"))))
                .andExpect(content().string(not(containsString("Inicio del período:"))));
    }

    @Test
    void recurrenteCompletadaConservaFechaDeRenovacionYSinDatosNoInventaFechas() throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        11L,
                                        "Alimentos",
                                        "Arroz",
                                        "kg",
                                        "RECURRENTE",
                                        "Arroz semanal",
                                        2,
                                        3,
                                        "01/09/2026",
                                        true,
                                        "Cada semana",
                                        3,
                                        2,
                                        LocalDate.of(2026, 9, 1),
                                        LocalDate.of(2026, 9, 8))));
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Satisfecha")))
                .andExpect(content().string(containsString("08/09/2026")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Las cantidades recibidas de más permanecen en el período actual.")))
                .andExpect(content().string(not(containsString("Ya se asignaron donaciones"))));
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenReturn(
                        List.of(
                                new NecesidadDTO(
                                        11L,
                                        "Alimentos",
                                        "Arroz",
                                        "kg",
                                        "RECURRENTE",
                                        "Arroz semanal",
                                        2,
                                        0,
                                        "01/09/2026",
                                        false,
                                        "Cada semana",
                                        0,
                                        2,
                                        null,
                                        null)));
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Próxima renovación prevista:"))))
                .andExpect(content().string(not(containsString("Inicio del período:"))));
    }

    @Test
    void sinNecesidadesMuestraEstadosVaciosYSinCatalogoBloqueaElAlta() throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD)).thenReturn(List.of());
        when(entidadClient.obtenerSubcategorias())
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY));

        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Todavía no registraste necesidades recurrentes.")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Todavía no registraste necesidades extraordinarias.")))
                .andExpect(content().string(containsString("No pudimos cargar las subcategorías")))
                .andExpect(content().string(containsString("disabled")));
    }

    @Test
    void altaValidaLlamaAlBackendConLaEntidadEnSesionYRedirigeConMensaje() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades")
                                .param("tipo", "RECURRENTE")
                                .param("subcategoriaId", "7")
                                .param("descripcion", "Arroz para el comedor")
                                .param("cantidad", "50")
                                .param("periodoTipo", "MES")
                                .param("periodoCantidad", "1")
                                .param("entidadBeneficiariaId", "999"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("exito", "Necesidad registrada correctamente."));

        ArgumentCaptor<NecesidadFormDTO> form = ArgumentCaptor.forClass(NecesidadFormDTO.class);
        verify(entidadClient).crearNecesidad(eq(ENTIDAD), form.capture());
        assertEquals(7L, form.getValue().getSubcategoriaId());
        assertEquals(0, new java.math.BigDecimal("50").compareTo(form.getValue().getCantidad()));
        assertTrue(form.getValue().esRecurrente());
    }

    @Test
    void altaInvalidaVuelveAMostrarElFormularioAbiertoConLosErroresYLoCargado() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades")
                                .param("tipo", "RECURRENTE")
                                .param("subcategoriaId", "7")
                                .param("descripcion", "Arroz integral para el comedor")
                                .param("cantidad", "-5")
                                .param("periodoTipo", "")
                                .param("periodoCantidad", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La cantidad debe ser mayor a cero")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Una necesidad recurrente necesita cada cuánto se repite")))
                .andExpect(
                        content()
                                .string(containsString("value=\"Arroz integral para el comedor\"")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "<option value=\"RECURRENTE\" selected=\"selected\">")));

        verify(entidadClient, never()).crearNecesidad(any(), any());
    }

    @Test
    void altaExtraordinariaConPeriodoSeRechazaEnElFormularioSinLlamarAlBackend() throws Exception {
        String html =
                mvc.perform(
                                post("/entidad-beneficiaria/necesidades")
                                        .param("tipo", "EXTRAORDINARIA")
                                        .param("subcategoriaId", "7")
                                        .param("descripcion", "Jabón tras la inundación")
                                        .param("cantidad", "30")
                                        .param("periodoTipo", "MES")
                                        .param("periodoCantidad", "2"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "Las necesidades extraordinarias no tienen periodo de repetición")))
                        .andExpect(content().string(containsString("value=\"30\"")))
                        .andExpect(content().string(containsString("necesidades.js")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        verify(entidadClient, never()).crearNecesidad(any(), any());
        // El re-render deja los campos de periodo ocultos y deshabilitados, para que un
        // reintento sin JS no vuelva a enviar el periodo.
        int grupo = html.indexOf("data-solo-recurrentes");
        assertTrue(
                grupo >= 0, "los campos de periodo deberían estar marcados como solo recurrentes");
        assertTrue(
                html.substring(grupo, html.indexOf('>', grupo)).contains("hidden"),
                "los campos de periodo deberían estar ocultos para extraordinarias");
        int campo = html.indexOf("name=\"periodoCantidad\"");
        assertTrue(campo >= 0, "el campo de cantidad de periodo debería estar en el form");
        int input = html.lastIndexOf("<input", campo);
        assertTrue(
                html.substring(input, html.indexOf('>', input)).contains("disabled"),
                "los campos de periodo deberían estar deshabilitados para extraordinarias");
    }

    @Test
    void rechazoDelBackendAlCrearSeMuestraEnLaMismaPantalla() throws Exception {
        doThrow(
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "No se encontro la subcategoria con ese id"))
                .when(entidadClient)
                .crearNecesidad(eq(ENTIDAD), any());

        mvc.perform(
                        post("/entidad-beneficiaria/necesidades")
                                .param("tipo", "EXTRAORDINARIA")
                                .param("subcategoriaId", "7")
                                .param("descripcion", "Sillas")
                                .param("cantidad", "30"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "No se encontro la subcategoria con ese id")))
                .andExpect(content().string(containsString("eb-banner--error")))
                .andExpect(content().string(containsString("id=\"nec-cantidad\"")))
                .andExpect(content().string(containsString("value=\"30\"")))
                .andExpect(content().string(not(containsString("value=\"30.0\""))));
    }

    @Test
    void edicionYBorradoSoloActuanSobreNecesidadesDeLaEntidad() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades/11/editar")
                                .param("descripcion", "Arroz integral")
                                .param("cantidad", "80"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("exito", "Necesidad actualizada correctamente."));
        mvc.perform(post("/entidad-beneficiaria/necesidades/10/eliminar"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("exito", "Necesidad eliminada."));
        mvc.perform(post("/entidad-beneficiaria/necesidades/77/eliminar"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(
                        flash().attribute("error", containsString("No encontramos esa necesidad")));
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades/11/editar")
                                .param("descripcion", "  ")
                                .param("cantidad", "80"))
                .andExpect(flash().attribute("error", containsString("Revisá los datos")));

        verify(entidadClient).actualizarNecesidad(11L, "Arroz integral", 80.0);
        verify(entidadClient).eliminarNecesidad(10L);
        verify(entidadClient, never()).eliminarNecesidad(77L);
        verify(entidadClient, times(1)).actualizarNecesidad(any(), any(), any());
    }

    @Test
    void cantidadExtraordinariaEsTextoFijoYRecurrenteAclaraElProximoPeriodo() throws Exception {
        String html =
                mvc.perform(get("/entidad-beneficiaria/necesidades"))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        assertFalse(Pattern.compile("<input[^>]*id=\"nec-cant-10\"[^>]*>").matcher(html).find());
        assertTrue(html.contains("Cantidad fija:"));
        var formulario =
                Pattern.compile(
                                "<form[^>]*action=\"/entidad-beneficiaria/necesidades/10/editar\"[^>]*>(.*?)</form>",
                                Pattern.DOTALL)
                        .matcher(html);
        assertTrue(formulario.find());
        assertFalse(formulario.group().contains("name=\"cantidad\""));
        var recurrente = Pattern.compile("<input[^>]*id=\"nec-cant-11\"[^>]*>").matcher(html);
        assertTrue(recurrente.find());
        assertFalse(recurrente.group().contains("readonly"));
        assertTrue(
                html.contains("Para solicitar una cantidad diferente, creá una nueva necesidad."));
        assertTrue(
                html.contains(
                        "La nueva cantidad se aplicará a partir del próximo período. El objetivo del período actual no cambia."));
        assertTrue(html.contains("action=\"/entidad-beneficiaria/necesidades/10/editar\""));
    }

    @Test
    void extraordinariaPermiteEditarDescripcionSinEnviarCantidad() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades/10/editar")
                                .param("descripcion", "Jabón para el comedor"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("exito", "Necesidad actualizada correctamente."));
        verify(entidadClient).actualizarNecesidad(10L, "Jabón para el comedor", null);
    }

    @Test
    void recurrenteSigueRequiriendoCantidadAlEditar() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades/11/editar")
                                .param("descripcion", "Arroz integral"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("error", "Indicá una cantidad mayor a cero."));
        verify(entidadClient, never()).actualizarNecesidad(any(), any(), any());
    }

    @Test
    void altaIncluyeConfirmacionAccesibleAntesDeCrear() throws Exception {
        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"nec-registro\"")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "aria-describedby=\"nec-confirmacion-mensaje\"")))
                .andExpect(content().string(containsString("Volver a editar")))
                .andExpect(content().string(containsString("Confirmar creación")));
    }

    @Test
    void extraordinariaPermiteEnviarDescripcionConLaMismaCantidad() throws Exception {
        mvc.perform(
                        post("/entidad-beneficiaria/necesidades/10/editar")
                                .param("descripcion", "Jabón para el comedor")
                                .param("cantidad", "30"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                .andExpect(flash().attribute("exito", "Necesidad actualizada correctamente."));
        verify(entidadClient).actualizarNecesidad(10L, "Jabón para el comedor", 30.0);
    }

    @Test
    void rechazoDeCantidadDelBackendSeMuestraEnNecesidades() throws Exception {
        String mensaje =
                "No se puede modificar la cantidad de una necesidad extraordinaria. Para solicitar una cantidad diferente, creá una nueva necesidad.";
        doThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, mensaje))
                .when(entidadClient)
                .actualizarNecesidad(10L, "Jabón", 50.0);
        var resultado =
                mvc.perform(
                                post("/entidad-beneficiaria/necesidades/10/editar")
                                        .param("descripcion", "Jabón")
                                        .param("cantidad", "50"))
                        .andExpect(redirectedUrl("/entidad-beneficiaria/necesidades"))
                        .andExpect(flash().attribute("error", mensaje))
                        .andExpect(flash().attributeCount(1))
                        .andReturn();
        mvc.perform(get("/entidad-beneficiaria/necesidades").flashAttrs(resultado.getFlashMap()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(mensaje)))
                .andExpect(content().string(containsString("eb-banner--error")));
    }

    @Test
    void mensajeFlashDeExitoSeRenderizaComoBannerAccesible() throws Exception {
        mvc.perform(
                        get("/entidad-beneficiaria/necesidades")
                                .flashAttr("exito", "Necesidad registrada correctamente."))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("eb-banner--exito")))
                .andExpect(content().string(containsString("role=\"status\"")))
                .andExpect(content().string(containsString("Necesidad registrada correctamente.")));
    }

    // ── Donaciones asignadas ──

    @Test
    void donacionesMuestranEstadoYSoloOfrecenLasAccionesQueCorrespondenACadaEntrega()
            throws Exception {
        when(entidadClient.obtenerDonacionesAsignadas(ENTIDAD))
                .thenReturn(
                        List.of(
                                donacion(20L, "Arroz", EstadoDonacion.EN_CAMINO),
                                donacion(19L, "Jabón", EstadoDonacion.ENTREGADA),
                                donacion(18L, "Frazadas", EstadoDonacion.ASIGNADA)));
        when(entregasClient.obtenerEntregas(ENTIDAD))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(
                                        1L, "EN_TRASLADO", List.of(20L, 21L), List.of()),
                                new EntregaEntidadDTO(
                                        2L,
                                        "ENTREGADA",
                                        List.of(19L),
                                        List.of("/uploads/entregas/a.jpg"))));

        String html =
                mvc.perform(get("/entidad-beneficiaria/donaciones-asignadas"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "dt-estado--progreso\">En traslado")))
                        .andExpect(content().string(containsString("dt-estado--exito\">Entregada")))
                        .andExpect(
                                content().string(containsString("dt-estado--progreso\">Asignada")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/entregas/1/confirmar\"")))
                        .andExpect(
                                content().string(containsString("enctype=\"multipart/form-data\"")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/entregas/1/no-recibida\"")))
                        .andExpect(
                                content().string(containsString("Esta entrega trae 2 donaciones")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/entregas/2/fotos\"")))
                        .andExpect(
                                content().string(containsString("src=\"/uploads/entregas/a.jpg\"")))
                        .andExpect(content().string(containsString("Agregar fotos")))
                        .andExpect(content().string(not(containsString("Fundación Solidaria"))))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertEquals(1, html.split("/confirmar\"", -1).length - 1);
        assertEquals(1, html.split("/fotos\"", -1).length - 1);
    }

    @Test
    void entregaAgrupaDonacionesNoConsecutivasConAccionesYFotosUnicas() throws Exception {
        when(entidadClient.obtenerDonacionesAsignadas(ENTIDAD))
                .thenReturn(
                        List.of(
                                donacion(20L, "Arroz", EstadoDonacion.EN_CAMINO),
                                donacion(19L, "Jabón", EstadoDonacion.ENTREGADA),
                                donacion(18L, "Frazadas", EstadoDonacion.ASIGNADA),
                                donacion(21L, "Fideos", EstadoDonacion.EN_CAMINO),
                                donacion(22L, "Toallas", EstadoDonacion.ENTREGADA),
                                donacion(17L, "Abrigos", EstadoDonacion.ASIGNADA)));
        when(entregasClient.obtenerEntregas(ENTIDAD))
                .thenReturn(
                        List.of(
                                new EntregaEntidadDTO(
                                        1L, "EN_TRASLADO", List.of(20L, 21L), List.of()),
                                new EntregaEntidadDTO(
                                        2L,
                                        "ENTREGADA",
                                        List.of(19L, 22L),
                                        List.of("/uploads/entregas/a.jpg"))));

        String html =
                mvc.perform(get("/entidad-beneficiaria/donaciones-asignadas"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "Esta entrega trae 2 donaciones: se confirman todas juntas.")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        String[] tarjetas = html.split("<div class=\"eb-donacion-card\">", -1);
        assertEquals(5, tarjetas.length);
        assertTrue(tarjetas[1].contains("Entrega #1"));
        assertTrue(tarjetas[1].contains(">Arroz</h3>"));
        assertTrue(tarjetas[1].contains(">Fideos</h3>"));
        assertTrue(tarjetas[1].indexOf(">Arroz</h3>") < tarjetas[1].indexOf(">Fideos</h3>"));
        assertTrue(tarjetas[4].contains("Entrega #2"));
        assertTrue(tarjetas[4].contains(">Jabón</h3>"));
        assertTrue(tarjetas[4].contains(">Toallas</h3>"));
        assertTrue(tarjetas[4].indexOf(">Jabón</h3>") < tarjetas[4].indexOf(">Toallas</h3>"));
        assertTrue(tarjetas[2].contains(">Frazadas</h3>"));
        assertTrue(tarjetas[3].contains(">Abrigos</h3>"));
        for (String tarjeta : List.of(tarjetas[2], tarjetas[3])) {
            assertFalse(tarjeta.contains("Entrega #"));
            assertFalse(tarjeta.contains("<form"));
        }
        assertEquals(6, html.split("class=\"eb-entrega-donacion\"", -1).length - 1);
        for (String unico :
                List.of(
                        "action=\"/entidad-beneficiaria/entregas/1/confirmar\"",
                        "action=\"/entidad-beneficiaria/entregas/1/no-recibida\"",
                        "action=\"/entidad-beneficiaria/entregas/2/fotos\"",
                        "src=\"/uploads/entregas/a.jpg\"",
                        "id=\"confirmar-entrega-1\"",
                        "id=\"fotos-entrega-2\"",
                        "aria-controls=\"confirmar-entrega-1\"",
                        "aria-controls=\"fotos-entrega-2\"")) {
            assertEquals(1, html.split(java.util.regex.Pattern.quote(unico), -1).length - 1, unico);
        }
    }

    @Test
    void sinDonacionesMuestraEstadoVacioYSinLogisticaAvisaYOcultaAcciones() throws Exception {
        when(entidadClient.obtenerDonacionesAsignadas(ENTIDAD)).thenReturn(List.of());
        mvc.perform(get("/entidad-beneficiaria/donaciones-asignadas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tenés donaciones asignadas aún.")));

        when(entidadClient.obtenerDonacionesAsignadas(ENTIDAD))
                .thenReturn(List.of(donacion(20L, "Arroz", EstadoDonacion.EN_CAMINO)));
        when(entregasClient.obtenerEntregas(ENTIDAD))
                .thenThrow(new ResourceAccessException("timeout"));
        mvc.perform(get("/entidad-beneficiaria/donaciones-asignadas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Logística no está disponible")))
                .andExpect(content().string(containsString("Arroz")))
                .andExpect(content().string(not(containsString("/confirmar\""))));
    }

    @Test
    void confirmarRecepcionGuardaFotosConfirmaYRegistraLasUrlsEnLogistica() throws Exception {
        when(entregasClient.obtenerEntregas(ENTIDAD))
                .thenReturn(
                        List.of(new EntregaEntidadDTO(1L, "EN_TRASLADO", List.of(20L), List.of())));
        when(almacenFotos.guardar(anyList())).thenReturn(List.of("/uploads/entregas/nueva.jpg"));
        var foto =
                new MockMultipartFile(
                        "fotos",
                        "recepcion.jpg",
                        "image/jpeg",
                        new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF});

        mvc.perform(multipart("/entidad-beneficiaria/entregas/1/confirmar").file(foto))
                .andExpect(redirectedUrl("/entidad-beneficiaria/donaciones-asignadas"))
                .andExpect(flash().attribute("exito", containsString("Recepción confirmada")));

        var orden = inOrder(entregasClient);
        orden.verify(entregasClient).confirmarRecepcion(1L);
        orden.verify(entregasClient).cargarFotos(1L, List.of("/uploads/entregas/nueva.jpg"));
    }

    @Test
    void accionesSobreEntregasAjenasOCaidasInformanElErrorSinTocarLogistica() throws Exception {
        when(entregasClient.obtenerEntregas(ENTIDAD))
                .thenReturn(
                        List.of(new EntregaEntidadDTO(1L, "EN_TRASLADO", List.of(20L), List.of())));

        mvc.perform(multipart("/entidad-beneficiaria/entregas/77/confirmar"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/donaciones-asignadas"))
                .andExpect(
                        flash().attribute("error", containsString("No encontramos esa entrega")));
        mvc.perform(post("/entidad-beneficiaria/entregas/1/no-recibida"))
                .andExpect(flash().attribute("exito", containsString("no fue recibida")));
        mvc.perform(multipart("/entidad-beneficiaria/entregas/1/fotos"))
                .andExpect(flash().attribute("error", containsString("ya recibidas")));

        verify(entregasClient, never()).confirmarRecepcion(any());
        verify(entregasClient).reportarNoRecibida(1L, null);
        verify(entregasClient, never()).cargarFotos(any(), any());
    }

    // ── Mapa de seguimiento ──

    @Test
    void mapaEmbebeLosCamionesQueVienenALaEntidadYApuntaElScriptASusPropiosEndpoints()
            throws Exception {
        when(entidadClient.obtenerTraslados(ENTIDAD))
                .thenReturn(List.of(new Segmento(20L, "Arroz", ENTIDAD, "Comedor Sur")));
        when(entidadClient.obtenerEventos(ENTIDAD, null))
                .thenReturn(
                        new PaginaEventos(
                                List.of(
                                        new Evento(
                                                100L,
                                                20L,
                                                "INICIO",
                                                OffsetDateTime.parse("2026-10-10T01:30:00Z"),
                                                "Inicio de ruta")),
                                null,
                                false));
        when(seguimientoClient.obtenerEntregas(List.of(20L)))
                .thenReturn(
                        new Logistica(
                                List.of(
                                        new Entrega(
                                                1L,
                                                List.of(20L),
                                                ENTIDAD,
                                                "Av. Siempreviva 742",
                                                -34.61,
                                                -58.38,
                                                "truck-a",
                                                "AA123BB",
                                                "ruta-1",
                                                new Ubicacion(
                                                        "truck-a",
                                                        -34.60,
                                                        -58.40,
                                                        Instant.parse("2026-10-10T01:35:00Z")))),
                                List.of()));

        mvc.perform(get("/entidad-beneficiaria/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"seguimiento-mapa\"")))
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "data-base-url=\"/entidad-beneficiaria/mapa-seguimiento\"")))
                .andExpect(content().string(containsString("mapa-seguimiento.js")))
                .andExpect(content().string(containsString("leaflet")))
                .andExpect(content().string(containsString("AA123BB")))
                .andExpect(content().string(containsString("Salió hacia tu organización")))
                .andExpect(content().string(not(containsString("Próximamente"))));

        mvc.perform(get("/entidad-beneficiaria/mapa-seguimiento/datos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.camiones[0].patente").value("AA123BB"))
                .andExpect(jsonPath("$.destinos[0].nombre").value("Comedor Sur"))
                .andExpect(jsonPath("$.entregasActivas").value(1));
        mvc.perform(get("/entidad-beneficiaria/mapa-seguimiento/eventos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos[0].descripcion", containsString("Donación #20")));
    }

    @Test
    void mapaSinDonacionesDisponiblesMuestraElAvisoEnLugarDeUnaPaginaDeError() throws Exception {
        when(entidadClient.obtenerTraslados(ENTIDAD))
                .thenThrow(new ResourceAccessException("timeout"));

        mvc.perform(get("/entidad-beneficiaria/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "No se pudo consultar el seguimiento de Donaciones")));
    }

    // ── Notificaciones ──

    @Test
    void notificacionesUsanLaBandejaDeLaEntidadConContadorYBotonReal() throws Exception {
        when(notificacionesClient.obtenerNotificacionesPorEntidad(ENTIDAD))
                .thenReturn(
                        List.of(
                                aviso(4L, "EN_CAMINO", false), aviso(3L, "ASIGNADA", false),
                                aviso(2L, "RECEPCION_CONFIRMADA", true),
                                        aviso(1L, "ENTREGA_FALLIDA", true)));

        String html =
                mvc.perform(get("/entidad-beneficiaria/notificaciones"))
                        .andExpect(status().isOk())
                        .andExpect(
                                content().string(containsString("Tenés 2 notificaciones sin leer")))
                        .andExpect(
                                content()
                                        .string(
                                                containsString(
                                                        "action=\"/entidad-beneficiaria/notificaciones/leidas\"")))
                        .andExpect(content().string(containsString("method=\"post\"")))
                        .andExpect(content().string(containsString("Texto del aviso 4")))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        assertEquals(2, html.split("No leída", -1).length - 1);
        assertEquals(2, html.split(">Leída</span>", -1).length - 1);
        for (String icono :
                List.of(
                        "bi-truck",
                        "bi-check-circle-fill",
                        "bi-box-seam-fill",
                        "bi-exclamation-triangle-fill")) {
            assertTrue(html.contains("class=\"bi " + icono + "\""), icono);
        }
        for (String variante : List.of("progreso", "exito", "fallo")) {
            assertTrue(html.contains("dt-notif-evento dt-estado--" + variante), variante);
        }
        verify(notificacionesClient).obtenerNotificacionesPorEntidad(ENTIDAD);
        verify(notificacionesClient, never()).obtenerNotificacionesPorDonante(any());
    }

    @Test
    void sinNotificacionesNoHayContadorYMarcarTodasRedirigeSoloSiElBackendAcepto()
            throws Exception {
        when(notificacionesClient.obtenerNotificacionesPorEntidad(ENTIDAD)).thenReturn(List.of());
        mvc.perform(get("/entidad-beneficiaria/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tenés notificaciones nuevas.")))
                .andExpect(content().string(not(containsString("eb-notif-banner__title"))));

        mvc.perform(post("/entidad-beneficiaria/notificaciones/leidas"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/notificaciones"));
        verify(notificacionesClient).marcarTodasComoLeidasPorEntidad(ENTIDAD);

        doThrow(new ResponseStatusException(HttpStatus.BAD_GATEWAY))
                .when(notificacionesClient)
                .marcarTodasComoLeidasPorEntidad(ENTIDAD);
        mvc.perform(post("/entidad-beneficiaria/notificaciones/leidas"))
                .andExpect(redirectedUrl("/entidad-beneficiaria/notificaciones"))
                .andExpect(
                        flash().attribute(
                                        "error",
                                        containsString("No pudimos marcar las notificaciones")));
    }

    // ── Backends caídos: la pantalla explica qué pasó en lugar de mostrar una página de error ──

    @Test
    void siElBackendNoRespondeCadaPantallaLoAvisaSinAfirmarQueNoHayDatos() throws Exception {
        var caido = new ResponseStatusException(HttpStatus.BAD_GATEWAY, "No se pudo consultar");
        when(entidadClient.obtenerNecesidades(ENTIDAD)).thenThrow(caido);
        when(entidadClient.obtenerDonacionesAsignadas(ENTIDAD)).thenThrow(caido);
        when(notificacionesClient.obtenerNotificacionesPorEntidad(ENTIDAD)).thenThrow(caido);

        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos cargar tus necesidades")))
                .andExpect(content().string(containsString("role=\"alert\"")))
                .andExpect(content().string(not(containsString("Todavía no registraste"))))
                .andExpect(content().string(not(containsString("Registrar necesidad"))));
        mvc.perform(get("/entidad-beneficiaria/donaciones-asignadas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos cargar tus donaciones")))
                .andExpect(
                        content()
                                .string(not(containsString("No tenés donaciones asignadas aún."))));
        mvc.perform(get("/entidad-beneficiaria/notificaciones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No pudimos cargar tus notificaciones")))
                .andExpect(
                        content().string(not(containsString("No tenés notificaciones nuevas."))));
    }

    @Test
    void usuarioSinEntidadAsociadaVeElMotivoYNoUnaPaginaDeError() throws Exception {
        when(entidadClient.obtenerNecesidades(ENTIDAD))
                .thenThrow(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Entidad beneficiaria no encontrada"));

        mvc.perform(get("/entidad-beneficiaria/necesidades"))
                .andExpect(status().isOk())
                .andExpect(
                        content()
                                .string(
                                        containsString(
                                                "Tu usuario no tiene una entidad beneficiaria asociada.")));
    }

    @Test
    void usuarioSinEntidadResueltaVeElMotivoEnTodasLasPantallasSinConsultarAlBackend()
            throws Exception {
        when(perfilActualService.entidadActualId()).thenReturn(Optional.empty());

        for (String ruta :
                List.of(
                        "/entidad-beneficiaria/necesidades",
                        "/entidad-beneficiaria/donaciones-asignadas",
                        "/entidad-beneficiaria/mapa-seguimiento",
                        "/entidad-beneficiaria/notificaciones")) {
            mvc.perform(get(ruta))
                    .andExpect(status().isOk())
                    .andExpect(
                            content()
                                    .string(
                                            containsString(
                                                    "Tu usuario no tiene una entidad beneficiaria asociada.")));
        }

        verify(entidadClient, never()).obtenerNecesidades(any());
        verify(entidadClient, never()).obtenerDonacionesAsignadas(any());
        verify(notificacionesClient, never()).obtenerNotificacionesPorEntidad(any());
    }

    @Test
    void siDonacionesNoRespondeLaEntidadVeQueNoEstaDisponibleYNoQueNoTieneEntidad()
            throws Exception {
        when(perfilActualService.entidadActualId())
                .thenThrow(new ResourceAccessException("Connection refused"));

        for (String ruta :
                List.of(
                        "/entidad-beneficiaria/necesidades",
                        "/entidad-beneficiaria/donaciones-asignadas",
                        "/entidad-beneficiaria/notificaciones")) {
            mvc.perform(get(ruta))
                    .andExpect(status().isOk())
                    .andExpect(content().string(containsString("Probá de nuevo en unos minutos.")))
                    .andExpect(
                            content()
                                    .string(
                                            not(
                                                    containsString(
                                                            "no tiene una entidad beneficiaria"))));
        }
        mvc.perform(get("/entidad-beneficiaria/mapa-seguimiento"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Donaciones no está disponible.")));
    }

    private DonacionAsignadaDTO donacion(Long id, String bien, EstadoDonacion estado) {
        return new DonacionAsignadaDTO(
                id,
                bien,
                "Campaña",
                "Alimentos",
                estado,
                "Ana Pérez",
                "12,5 kg",
                "30/08/2026",
                "05/09/2026",
                null,
                null,
                0,
                List.of());
    }

    private NotificacionDTO aviso(Long id, String tipo, boolean leida) {
        return new NotificacionDTO(
                id, "Aviso " + id, "Texto del aviso " + id, "09/10/2026 22:30", leida, tipo);
    }
}
