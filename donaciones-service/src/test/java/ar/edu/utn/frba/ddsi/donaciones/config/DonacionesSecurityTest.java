package ar.edu.utn.frba.ddsi.donaciones.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.donaciones.controllers.AsignacionConfigController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.CategoriasController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonacionSegmentadaController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonacionesDestacadasController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonacionesRecientesController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.DonanteController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.EntidadBeneficiariaController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.EstadisticasController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.HealthcheckController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.NotificacionLogisticaController;
import ar.edu.utn.frba.ddsi.donaciones.controllers.SubcategoriasController;
import ar.edu.utn.frba.ddsi.donaciones.dto.DonacionSegmentada.DonacionDepositoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.EntidadBeneficiaria.EntidadBeneficiariaDetalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.repositories.DonacionSegmentadaRepository;
import ar.edu.utn.frba.ddsi.donaciones.repositories.EntidadBeneficiariaRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionConfigService;
import ar.edu.utn.frba.ddsi.donaciones.services.CategoriasService;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionSegmentadaService;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import ar.edu.utn.frba.ddsi.donaciones.services.EntidadBeneficiariaService;
import ar.edu.utn.frba.ddsi.donaciones.services.ImportacionDonantesService;
import ar.edu.utn.frba.ddsi.donaciones.services.NotificacionLogisticaService;
import ar.edu.utn.frba.ddsi.donaciones.services.SubcategoriasService;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(
        controllers = {
            HealthcheckController.class,
            ar.edu.utn.frba.ddsi.donaciones.controllers.ImportacionesController.class,
            DonacionSegmentadaController.class,
            NotificacionLogisticaController.class,
            AsignacionConfigController.class,
            DonanteController.class,
            EstadisticasController.class,
            EntidadBeneficiariaController.class,
            DonacionesRecientesController.class,
            DonacionesDestacadasController.class,
            CategoriasController.class,
            SubcategoriasController.class
        },
        properties = {
            "app.jwt.secret=donaciones-test-secret-bien-largo-1234567890",
            "app.auth.internal-token=donaciones-test-internal-token"
        })
@Import(SecurityConfig.class)
class DonacionesSecurityTest {

    private static final String SECRETO = "donaciones-test-secret-bien-largo-1234567890";
    private static final String SECRETO_DESACTUALIZADO = "otro-secreto-completamente-distinto-0000";
    private static final String TOKEN_INTERNO = "donaciones-test-internal-token";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private DonacionSegmentadaService donacionSegmentadaService;
    @MockitoBean private NotificacionLogisticaService notificacionLogisticaService;
    @MockitoBean private AsignacionConfigService asignacionConfigService;
    @MockitoBean private DonanteService donanteService;
    @MockitoBean private ImportacionDonantesService importacionDonantesService;
    @MockitoBean private EntidadBeneficiariaService entidadBeneficiariaService;
    @MockitoBean private DonacionSegmentadaRepository donacionSegmentadaRepository;
    @MockitoBean private EntidadBeneficiariaRepository entidadBeneficiariaRepository;
    @MockitoBean private CategoriasService categoriasService;
    @MockitoBean private SubcategoriasService subcategoriasService;

    @Test
    void historialSoloParaAdministradoresYSubidaDevuelve202() throws Exception {
        when(importacionDonantesService.listar(0, 20))
                .thenReturn(new ImportacionDonantesService.Historial(List.of(), 0, 0, 0));
        mockMvc.perform(get("/importaciones")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/importaciones").header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/importaciones").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk());
        mockMvc.perform(
                        get("/importaciones/" + java.util.UUID.randomUUID())
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
        var archivo =
                new org.springframework.mock.web.MockMultipartFile(
                        "archivo", "datos.csv", "text/csv", "csv".getBytes());
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                .multipart("/donantes/importar-csv")
                                .file(archivo)
                                .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isAccepted());
    }

    @Test
    void detallesMapaSoloAdmitenTokenInternoOAdministrador() throws Exception {
        var url = "/donaciones-segmentadas/detalles-mapa";
        mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("[1]"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(
                        post(url)
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[1]"))
                .andExpect(status().isForbidden());
        mockMvc.perform(
                        post(url)
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[1]"))
                .andExpect(status().isOk());
        mockMvc.perform(
                        post(url)
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[1]"))
                .andExpect(status().isOk());
        mockMvc.perform(
                        post(url)
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[0]"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void destacadasPublicasYModificacionExclusivaDelAdministrador() throws Exception {
        when(donacionSegmentadaRepository.buscarDestacadas(any(), any(), any(), any()))
                .thenReturn(List.of());
        mockMvc.perform(get("/donaciones/destacadas")).andExpect(status().isOk());
        var url = "/donaciones-segmentadas/1/destacada";
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                                        url)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"esDestacada\":true}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                                        url)
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"esDestacada\":true}"))
                .andExpect(status().isUnauthorized());
        for (String token : List.of(tokenDonante(), tokenEntidadBeneficiaria())) {
            mockMvc.perform(
                            org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                    .patch(url)
                                    .header("Authorization", "Bearer " + token)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"esDestacada\":true}"))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                                        url)
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"esDestacada\":true}"))
                .andExpect(status().isNoContent());
        for (String body : List.of("{}", "{\"esDestacada\":null}")) {
            mockMvc.perform(
                            org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                                    .patch(url)
                                    .header("Authorization", "Bearer " + tokenAdmin())
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(body))
                    .andExpect(status().isBadRequest());
        }
        mockMvc.perform(
                        org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(
                                        "/donaciones-segmentadas/0/destacada")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"esDestacada\":false}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void healthSinTokenResponde200() throws Exception {
        mockMvc.perform(get("/health")).andExpect(status().isOk());
    }

    @Test
    void estadisticasSinTokenResponde200() throws Exception {
        mockMvc.perform(get("/estadisticas")).andExpect(status().isOk());
    }

    @Test
    void donacionesRecientesSinTokenResponde200() throws Exception {
        when(donacionSegmentadaRepository.buscarRecientes(any())).thenReturn(List.of());

        mockMvc.perform(get("/donaciones/recientes")).andExpect(status().isOk());
    }

    @Test
    void elRestoDeDonacionesSiguePidiendoToken() throws Exception {
        mockMvc.perform(get("/donaciones/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void detalleDeEntidadSinTokenResponde200() throws Exception {
        when(entidadBeneficiariaService.buscarPorId(1L))
                .thenReturn(
                        new EntidadBeneficiariaDetalleDTO(
                                1L, "Fundación Los Pinos", null, null, List.of(), null, List.of()));

        mockMvc.perform(get("/entidades-beneficiarias/1")).andExpect(status().isOk());
    }

    @Test
    void listadoDeEntidadesSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/entidades-beneficiarias")).andExpect(status().isUnauthorized());
    }

    @Test
    void representantesDeEntidadSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/entidades-beneficiarias/1/representantes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void donantesSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/donantes/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void donantesConTokenExpiradoResponde401() throws Exception {
        String expirado =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                        .expiration(new Date(System.currentTimeMillis() - 60_000)));

        mockMvc.perform(get("/donantes/7").header("Authorization", "Bearer " + expirado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void donantesConSecretoDistintoResponde401() throws Exception {
        String firmadoPorOtro =
                tokenFirmadoCon(
                        SECRETO_DESACTUALIZADO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/donantes/7").header("Authorization", "Bearer " + firmadoPorOtro))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void donantesConRefreshTokenResponde401() throws Exception {
        String refresh =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("type", "refresh")
                                        .claim("jti", "abc-123")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/donantes/7").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void donantesConTokenDonanteResponde200() throws Exception {
        mockMvc.perform(get("/donantes/7").header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isOk());
    }

    @Test
    void altaDeDonanteHumanoSinTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/donantes/humanos")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteHumanoJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void altaDeDonanteHumanoConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/donantes/humanos")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteHumanoJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    void altaDeDonanteHumanoConInternalTokenResponde201() throws Exception {
        mockMvc.perform(
                        post("/donantes/humanos")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteHumanoJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void altaDeDonanteHumanoConTokenAdminResponde201() throws Exception {
        mockMvc.perform(
                        post("/donantes/humanos")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteHumanoJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void altaDeDonanteJuridicoSinTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/donantes/juridicos")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteJuridicoJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void altaDeDonanteJuridicoConInternalTokenResponde201() throws Exception {
        mockMvc.perform(
                        post("/donantes/juridicos")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(donanteJuridicoJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void altaDeEntidadBeneficiariaSinTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/entidades-beneficiarias")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(entidadBeneficiariaJson()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void altaDeEntidadBeneficiariaConInternalTokenResponde201() throws Exception {
        mockMvc.perform(
                        post("/entidades-beneficiarias")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(entidadBeneficiariaJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void perfilDeDonantePorUsuarioAuthSiguePidiendoToken() throws Exception {
        mockMvc.perform(get("/donantes/por-usuario-auth/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void perfilDeEntidadPorUsuarioAuthSiguePidiendoToken() throws Exception {
        mockMvc.perform(get("/entidades-beneficiarias/por-usuario-auth/7"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarSegmentadasSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/donaciones-segmentadas").param("estado", "Asignada"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listarSegmentadasConInternalTokenResponde200() throws Exception {
        when(donacionSegmentadaService.listarPorEstado("Asignada")).thenReturn(List.of());

        mockMvc.perform(
                        get("/donaciones-segmentadas")
                                .param("estado", "Asignada")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO))
                .andExpect(status().isOk());
    }

    @Test
    void listarSegmentadasConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        get("/donaciones-segmentadas")
                                .param("estado", "Asignada")
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
    }

    @Test
    void listarSegmentadasConTokenAdminResponde200() throws Exception {
        when(donacionSegmentadaService.listarPorEstado("Asignada")).thenReturn(List.of());

        mockMvc.perform(
                        get("/donaciones-segmentadas")
                                .param("estado", "Asignada")
                                .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk());
    }

    @Test
    void gestionRestConservaFiltrosYPermisosDeAdministradorOTokenInterno() throws Exception {
        String ruta = "/donaciones-segmentadas/gestion?estado=Asignada&fechaVencimiento=2026-12-15";
        LocalDate vencimiento = LocalDate.of(2026, 12, 15);
        when(donacionSegmentadaService.listarParaGestion("Asignada", vencimiento))
                .thenReturn(
                        List.of(
                                new DonacionDepositoResponseDTO(
                                        17L,
                                        "Donante",
                                        "Arroz",
                                        2.0,
                                        vencimiento,
                                        "Asignada",
                                        4L,
                                        "Comedor",
                                        false,
                                        LocalDate.of(2026, 11, 19))));

        mockMvc.perform(get(ruta)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(ruta).header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get(ruta).header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(17))
                .andExpect(jsonPath("$[0].estado").value("Asignada"))
                .andExpect(jsonPath("$[0].fechaVencimiento").value("2026-12-15"));
        mockMvc.perform(
                        get(ruta)
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(17));
        verify(donacionSegmentadaService, times(2)).listarParaGestion("Asignada", vencimiento);
    }

    @Test
    void notificacionConInternalTokenResponde200() throws Exception {
        mockMvc.perform(
                        post("/notificaciones-logistica")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"donacionIds\":[10],\"entidadId\":1,\"tipo\":\"EN_CAMINO\",\"titulo\":\"Tu_entrega\",\"mensaje\":\"hola\",\"fechaEmision\":\"2026-01-01T00:00:00Z\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void notificacionConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/notificaciones-logistica")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"donacionIds\":[10],\"entidadId\":1,\"tipo\":\"EN_CAMINO\",\"titulo\":\"Tu_entrega\",\"mensaje\":\"hola\",\"fechaEmision\":\"2026-01-01T00:00:00Z\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void asignacionConfigSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/admin/asignacion-config")).andExpect(status().isUnauthorized());
    }

    @Test
    void asignacionConfigConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        get("/admin/asignacion-config")
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
    }

    @Test
    void asignacionConfigConTokenAdminResponde200() throws Exception {
        mockMvc.perform(
                        get("/admin/asignacion-config")
                                .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isOk());
    }

    @Test
    void asignacionConfigConInternalTokenResponde401() throws Exception {
        mockMvc.perform(
                        get("/admin/asignacion-config")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO))
                .andExpect(status().isUnauthorized());
    }

    // El catálogo se administra desde el panel: escribirlo es exclusivo de ADMINISTRADOR.
    // Antes estas rutas caían en anyRequest().authenticated() y las escribía cualquier donante.

    @Test
    void listarCategoriasSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/categorias")).andExpect(status().isUnauthorized());
    }

    @Test
    void listarCategoriasConTokenDonanteResponde200() throws Exception {
        when(categoriasService.obtenerTodas(any(), any())).thenReturn(Page.empty());

        mockMvc.perform(get("/categorias").header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isOk());
    }

    @Test
    void altaDeCategoriaSinTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/categorias")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void altaDeCategoriaConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/categorias")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isForbidden());
    }

    /**
     * El token interno no abre la puerta del catálogo. Ni siquiera autentica la request por sí solo
     * (el filtro JWT solo lee la cabecera Authorization), así que la respuesta es 401 y no 403.
     */
    @Test
    void altaDeCategoriaConInternalTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/categorias")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void altaDeCategoriaConTokenAdminResponde201() throws Exception {
        mockMvc.perform(
                        post("/categorias")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isCreated());
    }

    @Test
    void edicionDeCategoriaConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        put("/categorias/1")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void edicionDeCategoriaConTokenAdminResponde200() throws Exception {
        mockMvc.perform(
                        put("/categorias/1")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"nombre\":\"Higiene\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void altaDeSubcategoriaConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/subcategorias")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(subcategoriaJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    void altaDeSubcategoriaConTokenAdminResponde201() throws Exception {
        mockMvc.perform(
                        post("/subcategorias")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(subcategoriaJson()))
                .andExpect(status().isCreated());
    }

    @Test
    void edicionDeSubcategoriaConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        put("/subcategorias/1")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(subcategoriaEditableJson()))
                .andExpect(status().isForbidden());
    }

    @Test
    void edicionDeSubcategoriaConTokenAdminResponde200() throws Exception {
        mockMvc.perform(
                        put("/subcategorias/1")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(subcategoriaEditableJson()))
                .andExpect(status().isOk());
    }

    @Test
    void listarSubcategoriasConTokenEntidadResponde200() throws Exception {
        when(subcategoriasService.obtenerTodas(any(), any(), any())).thenReturn(Page.empty());

        mockMvc.perform(
                        get("/subcategorias")
                                .header("Authorization", "Bearer " + tokenEntidadBeneficiaria()))
                .andExpect(status().isOk());
    }

    private String subcategoriaJson() {
        return """
                {"nombre":"Jabón","categoriaId":1,"tipo":"SIMPLE","unidad":"UNIDADES"}
                """;
    }

    private String subcategoriaEditableJson() {
        return """
                {"nombre":"Jabón de manos","tipo":"SIMPLE","unidad":"UNIDADES"}
                """;
    }

    private String donanteHumanoJson() {
        return """
                {"tipoDocumento":"DNI","documento":"30123456",
                 "mediosDeContacto":[{"valor":"ana@example.com","tipo":"EMAIL","esDefault":true}],
                 "nombre":"Ana","apellido":"Pérez","fechaNacimiento":"1990-05-12","genero":"FEMININO",
                 "direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"},
                 "usuarioAuthId":55}
                """;
    }

    private String donanteJuridicoJson() {
        return """
                {"tipoDocumento":"CUIT","documento":"30-71012345-9",
                 "mediosDeContacto":[{"valor":"ong@example.com","tipo":"EMAIL","esDefault":true}],
                 "razonSocial":"Fundación Prueba","rubro":"Educación","tipoJuridico":"ONG",
                 "representantes":[{"usuarioAuthId":61,
                    "mediosDeContacto":[{"valor":"rep@example.com","tipo":"EMAIL","esDefault":true}]}],
                 "direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"}}
                """;
    }

    private String entidadBeneficiariaJson() {
        return """
                {"razonSocial":"Comedor Prueba",
                 "direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"},
                 "telefono":{"valor":"1140000000","tipo":"TELEFONO","esDefault":true},
                 "representantes":[{"mediosDeContacto":[{"valor":"rep@example.com","tipo":"EMAIL","esDefault":true}]}],
                 "tipo":"COMEDOR"}
                """;
    }

    private String tokenDonante() {
        return tokenFirmadoCon(
                SECRETO,
                builder ->
                        builder.subject("7")
                                .claim("rol", "DONANTE_HUMANO")
                                .expiration(new Date(System.currentTimeMillis() + 60_000)));
    }

    private String tokenAdmin() {
        return tokenFirmadoCon(
                SECRETO,
                builder ->
                        builder.subject("1")
                                .claim("rol", "ADMINISTRADOR")
                                .expiration(new Date(System.currentTimeMillis() + 60_000)));
    }

    private String tokenEntidadBeneficiaria() {
        return tokenFirmadoCon(
                SECRETO,
                builder ->
                        builder.subject("9")
                                .claim("rol", "REPRESENTANTE_ENTIDAD_BENEFICIARIA")
                                .expiration(new Date(System.currentTimeMillis() + 60_000)));
    }

    private String tokenFirmadoCon(
            String secretoDeFirma, java.util.function.Consumer<io.jsonwebtoken.JwtBuilder> claims) {
        SecretKey key = Keys.hmacShaKeyFor(secretoDeFirma.getBytes(StandardCharsets.UTF_8));
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder().signWith(key);
        claims.accept(builder);
        return builder.compact();
    }
}
