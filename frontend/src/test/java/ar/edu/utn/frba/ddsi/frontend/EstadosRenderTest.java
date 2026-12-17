package ar.edu.utn.frba.ddsi.frontend;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.frontend.integration.LogisticaRestClient.*;
import ar.edu.utn.frba.ddsi.frontend.models.dto.*;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import ar.edu.utn.frba.ddsi.frontend.models.presentation.CatalogoEstados;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Controller;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.templateresolver.SpringResourceTemplateResolver;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;

/** Renderiza las plantillas reales sin depender de servicios externos ni datos de usuarios. */
@SpringJUnitConfig(EstadosRenderTest.Config.class)
@WebAppConfiguration
class EstadosRenderTest {
    @Autowired private WebApplicationContext context;
    private MockMvc mvc;

    private static final List<String> BACKEND =
            List.of(
                    "Deposito",
                    "Asignada",
                    "ListaParaEntregar",
                    "EnTraslado",
                    "Entregada",
                    "EntregaFallida",
                    "Vencida");
    private static final Pattern BADGE =
            Pattern.compile("<span class=\"dt-badge dt-estado--[^\"]+\"[^>]*>[^<]*</span>");

    @BeforeEach
    void configurar() {
        mvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void donacionesTienenLasMismasEtiquetasYVariantesEnLosTresPortales() throws Exception {
        List<String> esperados =
                List.of(
                        "<span class=\"dt-badge dt-estado--pendiente\">En depósito</span>",
                        "<span class=\"dt-badge dt-estado--progreso\">Asignada</span>",
                        "<span class=\"dt-badge dt-estado--progreso\">Lista para entregar</span>",
                        "<span class=\"dt-badge dt-estado--progreso\">En traslado</span>",
                        "<span class=\"dt-badge dt-estado--exito\">Entregada</span>",
                        "<span class=\"dt-badge dt-estado--fallo\">Entrega fallida</span>",
                        "<span class=\"dt-badge dt-estado--fallo\">Vencida</span>");
        for (String pagina : List.of("donante", "entidad", "deposito")) {
            String html = renderizar(pagina);
            assertEquals(esperados, badges(html), pagina);
            assertFalse(html.contains(">En camino</span>"), pagina);
            assertFalse(html.contains(">Recibida</span>"), pagina);
            if (pagina.equals("deposito")) {
                assertTrue(html.contains("value=\"Vencida\">Vencida</option>"));
                assertTrue(html.contains("value=\"EnTraslado\">En traslado</option>"));
            }
        }
    }

    @Test
    void misionesMuestranUnEstadoCadaUnaEInsigniasConservanSuFecha() throws Exception {
        String html = renderizar("incentivos");
        var estados = badges(html);
        assertEquals(7, estados.size());
        assertTrue(estados.get(0).contains(">Pendiente</span>"));
        assertTrue(estados.get(1).contains(">En curso</span>"));
        assertTrue(estados.get(2).contains(">Completada</span>"));
        assertTrue(estados.get(3).contains(">Próximamente</span>"));
        assertTrue(estados.get(4).contains(">Completada</span>"));
        assertTrue(estados.get(5).contains(">Ganada</span>"));
        assertTrue(estados.get(6).contains(">No ganada</span>"));
        assertTrue(html.contains("Ganada el 19/10/2026"));
    }

    @Test
    void logisticaIncluyeTodosLosEstadosDeEntregaYCamion() throws Exception {
        var estados = badges(renderizar("logistica"));
        assertEquals(7, estados.size());
        for (String etiqueta :
                List.of(
                        "En ruta",
                        "Disponible",
                        "Pendiente",
                        "Planificada",
                        "En traslado",
                        "Entregada",
                        "No recibida")) {
            assertTrue(
                    estados.stream().anyMatch(b -> b.contains(">" + etiqueta + "</span>")),
                    etiqueta);
        }
    }

    @Test
    void necesidadesMuestranBadgeSegunAvance() throws Exception {
        var estados = badges(renderizar("necesidades"));
        assertEquals(3, estados.size());
        assertTrue(estados.get(0).contains("dt-estado--pendiente\">Pendiente"));
        assertTrue(estados.get(1).contains("dt-estado--progreso\">En proceso"));
        assertTrue(estados.get(2).contains("dt-estado--exito\">Satisfecha"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"avisos-donante", "avisos-entidad"})
    void lecturaEIconosSonAccesiblesYCompartidos(String pagina) throws Exception {
        String html = renderizar(pagina);
        assertEquals(4, html.split(">Leída</span>", -1).length - 1);
        assertEquals(5, html.split(">No leída</span>", -1).length - 1);
        assertEquals(5, html.split("class=\"dt-notif-dot\"", -1).length - 1);
        for (String icono :
                List.of(
                        "bi-truck",
                        "bi-check-circle-fill",
                        "bi-box-seam-fill",
                        "bi-award-fill",
                        "bi-arrow-up-circle-fill",
                        "bi-exclamation-triangle-fill",
                        "bi-bell-fill")) {
            assertTrue(html.contains("class=\"bi " + icono + "\""), icono);
        }
        assertTrue(html.contains("dt-notif-evento dt-estado--neutral"));
        assertFalse(html.contains("notif-card--leida"));
        assertFalse(html.contains("<script>alert"));
    }

    @Test
    void estadosAusentesYDesconocidosNoProducenBadgesVacios() throws Exception {
        var estados = badges(renderizar("desconocidos"));
        assertEquals(2, estados.size());
        assertTrue(
                estados.stream().allMatch(b -> b.contains("dt-estado--neutral\">Sin información")));
    }

    private List<String> badges(String html) {
        return BADGE.matcher(html).results().map(m -> m.group()).toList();
    }

    private String renderizar(String pagina) throws Exception {
        String html =
                mvc.perform(get("/preview/" + pagina))
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString(StandardCharsets.UTF_8);
        // Vistas locales de prueba para verificar en navegador los mismos HTML y CSS del producto.
        Path salida = Path.of("target", "estados-preview");
        Files.createDirectories(salida.resolve("css"));
        try (var estilos = Files.list(Path.of("src/main/resources/static/css"))) {
            for (Path css : estilos.toList()) {
                Files.copy(
                        css,
                        salida.resolve("css").resolve(css.getFileName()),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        }
        Files.writeString(salida.resolve(pagina + ".html"), html, StandardCharsets.UTF_8);
        return html;
    }

    @Controller
    @TestComponent
    static class Paginas {
        @GetMapping("/preview/{pagina}")
        String pagina(@PathVariable String pagina, Model model) {
            model.addAttribute("menuItems", List.of());
            model.addAttribute("rutaActual", "/preview/" + pagina);
            model.addAttribute("cssAdicional", "donante.css");
            model.addAttribute("maximoFotos", 10);
            model.addAttribute("sinDatos", false);
            switch (pagina) {
                case "donante" -> {
                    model.addAttribute("entidadesAyudadas", List.of());
                    model.addAttribute(
                            "donaciones",
                            BACKEND.stream()
                                    .map(
                                            estado ->
                                                    new DonacionDTO(
                                                            1L,
                                                            "Donación de alimentos",
                                                            "Alimentos",
                                                            EstadoDonacion.desdeBackend(estado),
                                                            "Comedor",
                                                            LocalDate.of(2026, 10, 19)))
                                    .toList());
                    return "donante/mis-donaciones";
                }
                case "entidad" -> {
                    model.addAttribute("cssAdicional", "entidad-beneficiaria.css");
                    var donaciones =
                            BACKEND.stream()
                                    .map(
                                            estado ->
                                                    new DonacionAsignadaDTO(
                                                            (long) BACKEND.indexOf(estado),
                                                            "Arroz",
                                                            "Alimentos",
                                                            "Alimentos",
                                                            EstadoDonacion.desdeBackend(estado),
                                                            "Donante",
                                                            "10 kg",
                                                            "19/10/2026",
                                                            "19/10/2026",
                                                            null,
                                                            null,
                                                            0,
                                                            List.of()))
                                    .toList();
                    model.addAttribute("donaciones", donaciones);
                    model.addAttribute(
                            "gruposDonaciones",
                            donaciones.stream()
                                    .map(
                                            donacion ->
                                                    new GrupoDonacionesEntidadDTO(
                                                            List.of(donacion)))
                                    .toList());
                    return "entidadBeneficiaria/donaciones-asignadas";
                }
                case "deposito", "desconocidos" -> {
                    model.addAttribute("cssAdicional", "admin.css");
                    var estados =
                            pagina.equals("desconocidos")
                                    ? Arrays.asList(null, "NUEVO_ESTADO")
                                    : BACKEND;
                    model.addAttribute(
                            "donaciones",
                            estados.stream()
                                    .map(
                                            estado ->
                                                    new DonacionDepositoDTO(
                                                            1L, "Donante", "Arroz", 10.0, null,
                                                            estado, null, null, List.of(), Map.of(),
                                                            false, null))
                                    .toList());
                    return "admin/gestion-deposito";
                }
                case "logistica" -> {
                    model.addAttribute("cssAdicional", "admin.css");
                    model.addAttribute(
                            "seguimiento",
                            new SeguimientoMapaDTO(List.of(), List.of(), 0, true, List.of(), null));
                    model.addAttribute(
                            "camiones",
                            List.of(
                                    new CamionDTO("1", "AA123BB", 10.0, 2.0, 1000.0, true),
                                    new CamionDTO("2", "CC456DD", 10.0, 2.0, 1000.0, false)));
                    model.addAttribute(
                            "entregasPorCamion",
                            Map.of(
                                    "1",
                                    List.of(
                                                    "PENDIENTE",
                                                    "PLANIFICADA",
                                                    "EN_TRASLADO",
                                                    "ENTREGADA",
                                                    "NO_RECIBIDA")
                                            .stream()
                                            .map(
                                                    e ->
                                                            new EntregaCamion(
                                                                    1L,
                                                                    "1",
                                                                    e,
                                                                    new EntidadEntrega(
                                                                            1L,
                                                                            new DireccionEntrega(
                                                                                    0.0,
                                                                                    0.0,
                                                                                    "Dirección")),
                                                                    List.of()))
                                            .toList()));
                    return "admin/logistica";
                }
                case "incentivos" -> {
                    var misiones = new ArrayList<MisionProgresoDTO>();
                    for (EstadoMision estado : EstadoMision.values()) {
                        misiones.add(
                                new MisionProgresoDTO(
                                        (long) misiones.size(),
                                        "Misión",
                                        "Descripción",
                                        "Solidario",
                                        1,
                                        10,
                                        estado,
                                        false));
                    }
                    misiones.add(
                            new MisionProgresoDTO(
                                    4L,
                                    "Misión futura",
                                    "Descripción",
                                    "Solidario",
                                    0,
                                    10,
                                    EstadoMision.EN_CURSO,
                                    true));
                    misiones.add(
                            new MisionProgresoDTO(
                                    5L,
                                    "Misión completada futura",
                                    "Descripción",
                                    "Solidario",
                                    10,
                                    10,
                                    EstadoMision.COMPLETADA,
                                    true));
                    model.addAttribute(
                            "resumenIncentivos",
                            new IncentivosResumenDTO(
                                    1,
                                    2,
                                    misiones,
                                    List.of(
                                            new InsigniaProgresoDTO(
                                                    1L,
                                                    null,
                                                    "Solidario",
                                                    true,
                                                    LocalDate.of(2026, 10, 19)),
                                            new InsigniaProgresoDTO(
                                                    2L, null, "Colaborador", false, null))));
                    return "donante/incentivos";
                }
                case "necesidades" -> {
                    model.addAttribute("cssAdicional", "entidad-beneficiaria.css");
                    model.addAttribute("necesidadForm", new NecesidadFormDTO());
                    model.addAttribute("subcategoriasPorCategoria", Map.of());
                    model.addAttribute("recurrentes", List.of());
                    model.addAttribute(
                            "extraordinarias",
                            List.of(
                                    necesidad(1L, 0, false),
                                    necesidad(2L, 5, false),
                                    necesidad(3L, 10, true)));
                    return "entidadBeneficiaria/necesidades";
                }
                default -> {
                    boolean entidad = pagina.equals("avisos-entidad");
                    model.addAttribute(
                            "cssAdicional", entidad ? "entidad-beneficiaria.css" : "donante.css");
                    var tipos =
                            Arrays.asList(
                                    "ASIGNADA",
                                    "EN_CAMINO",
                                    "RECEPCION_CONFIRMADA",
                                    "MISION_CUMPLIDA",
                                    "ENTREGA_FALLIDA",
                                    "CAMBIO_CATEGORIA",
                                    "DESCONOCIDO",
                                    null,
                                    "<script>alert(1)</script>");
                    var avisos = new ArrayList<NotificacionDTO>();
                    for (int i = 0; i < tipos.size(); i++) {
                        avisos.add(
                                new NotificacionDTO(
                                        (long) i,
                                        "Aviso",
                                        "Texto del aviso",
                                        "19/10/2026",
                                        i < 4,
                                        tipos.get(i)));
                    }
                    model.addAttribute("notificaciones", avisos);
                    model.addAttribute("noLeidas", 5);
                    return entidad
                            ? "entidadBeneficiaria/notificaciones"
                            : "donante/notificaciones";
                }
            }
        }

        private NecesidadDTO necesidad(Long id, double recibida, boolean satisfecha) {
            return new NecesidadDTO(
                    id,
                    "Alimentos",
                    "Arroz",
                    "kg",
                    "EXTRAORDINARIA",
                    "Alimentos para el comedor",
                    10,
                    recibida,
                    "19/10/2026",
                    satisfecha,
                    null,
                    recibida,
                    10,
                    null,
                    null);
        }
    }

    @TestConfiguration
    @EnableWebMvc
    static class Config {
        @Bean
        Paginas paginas() {
            return new Paginas();
        }

        @Bean("estados")
        CatalogoEstados estados() {
            return new CatalogoEstados();
        }

        @Bean
        SpringResourceTemplateResolver templates(ApplicationContext context) {
            var templates = new SpringResourceTemplateResolver();
            templates.setApplicationContext(context);
            templates.setPrefix("classpath:/templates/");
            templates.setSuffix(".html");
            templates.setCharacterEncoding("UTF-8");
            return templates;
        }

        @Bean
        SpringTemplateEngine engine(SpringResourceTemplateResolver templates) {
            var engine = new SpringTemplateEngine();
            engine.setTemplateResolver(templates);
            return engine;
        }

        @Bean
        ThymeleafViewResolver resolver(SpringTemplateEngine engine) {
            var resolver = new ThymeleafViewResolver();
            resolver.setTemplateEngine(engine);
            resolver.setCharacterEncoding("UTF-8");
            return resolver;
        }
    }
}
