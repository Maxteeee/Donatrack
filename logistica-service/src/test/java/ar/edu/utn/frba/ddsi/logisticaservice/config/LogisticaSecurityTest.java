package ar.edu.utn.frba.ddsi.logisticaservice.config;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.logisticaservice.controllers.EntregaController;
import ar.edu.utn.frba.ddsi.logisticaservice.controllers.RoutingCallbackController;
import ar.edu.utn.frba.ddsi.logisticaservice.controllers.RutaController;
import ar.edu.utn.frba.ddsi.logisticaservice.controllers.ubicacion_controllers.CamionSimulacionController;
import ar.edu.utn.frba.ddsi.logisticaservice.controllers.ubicacion_controllers.UbicacionSseController;
import ar.edu.utn.frba.ddsi.logisticaservice.messaging.sse.UbicacionSseListener;
import ar.edu.utn.frba.ddsi.logisticaservice.services.EntregaService;
import ar.edu.utn.frba.ddsi.logisticaservice.services.RoutingCallbackService;
import ar.edu.utn.frba.ddsi.logisticaservice.services.RutaService;
import ar.edu.utn.frba.ddsi.logisticaservice.simulator.CamionSimulador;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.List;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(
        controllers = {
            RoutingCallbackController.class,
            RutaController.class,
            CamionSimulacionController.class,
            UbicacionSseController.class,
            EntregaController.class
        },
        properties = {
            "app.jwt.secret=logistica-test-secret-bien-largo-1234567890",
            "app.auth.internal-token=logistica-test-internal-token"
        })
@Import(SecurityConfig.class)
class LogisticaSecurityTest {

    private static final String SECRETO = "logistica-test-secret-bien-largo-1234567890";
    private static final String SECRETO_DESACTUALIZADO = "otro-secreto-completamente-distinto-0000";
    private static final String TOKEN_INTERNO = "logistica-test-internal-token";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private RoutingCallbackService routingCallbackService;
    @MockitoBean private RutaService rutaService;
    @MockitoBean private CamionSimulador camionSimulador;
    @MockitoBean private UbicacionSseListener ubicacionSseListener;
    @MockitoBean private EntregaService entregaService;

    @Test
    void rutasSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/rutas")).andExpect(status().isUnauthorized());
    }

    @Test
    void rutasConTokenExpiradoResponde401() throws Exception {
        String expirado =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                        .expiration(new Date(System.currentTimeMillis() - 60_000)));

        mockMvc.perform(get("/rutas").header("Authorization", "Bearer " + expirado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rutasConSecretoDistintoResponde401() throws Exception {
        String firmadoPorOtro =
                tokenFirmadoCon(
                        SECRETO_DESACTUALIZADO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/rutas").header("Authorization", "Bearer " + firmadoPorOtro))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rutasConRefreshTokenResponde401() throws Exception {
        String refresh =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("type", "refresh")
                                        .claim("jti", "abc-123")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/rutas").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rutasConTokenValidoResponde200() throws Exception {
        when(rutaService.obtenerTodas()).thenReturn(List.of());

        mockMvc.perform(get("/rutas").header("Authorization", "Bearer " + tokenValido()))
                .andExpect(status().isOk());
    }

    @Test
    void rutasConTokenPorQueryParamResponde200() throws Exception {
        when(rutaService.obtenerTodas()).thenReturn(List.of());

        mockMvc.perform(get("/rutas").param("token", tokenValido())).andExpect(status().isOk());
    }

    @Test
    void callbackExternoSinAutenticacionResponde200() throws Exception {
        mockMvc.perform(
                        post("/routing/callback")
                                .contentType(MediaType.TEXT_PLAIN)
                                .header("X-Signature", "firma-de-prueba")
                                .content("{\"ok\":true}"))
                .andExpect(status().isOk());
    }

    @Test
    void entregadasConfirmadasSinTokenResponde200() throws Exception {
        when(entregaService.obtenerEntregadas()).thenReturn(List.of());

        mockMvc.perform(get("/entregas/entregadas")).andExpect(status().isOk());
    }

    @Test
    void listadoDeEntregasSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/entregas")).andExpect(status().isUnauthorized());
    }

    @Test
    void detalleDeEntregaSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/entregas/1")).andExpect(status().isUnauthorized());
    }

    @Test
    void planificarConTokenAdminResponde204() throws Exception {
        mockMvc.perform(
                        post("/rutas/planificar-dia-siguiente")
                                .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void planificarConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/rutas/planificar-dia-siguiente")
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
    }

    @Test
    void planificarConSoloInternalTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/rutas/planificar-dia-siguiente")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void simularConTokenAdminResponde202() throws Exception {
        mockMvc.perform(
                        post("/camiones/1/ubicacion/simular/iniciar")
                                .header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isAccepted());
    }

    @Test
    void simularConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/camiones/1/ubicacion/simular/iniciar")
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isForbidden());
    }

    @Test
    void streamSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/camiones/ubicaciones/stream")).andExpect(status().isUnauthorized());
    }

    @Test
    void streamConTokenPorQueryParamResponde200() throws Exception {
        when(ubicacionSseListener.suscribir()).thenReturn(new SseEmitter());

        mockMvc.perform(get("/camiones/ubicaciones/stream").param("token", tokenValido()))
                .andExpect(status().isOk());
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

    private String tokenValido() {
        return tokenFirmadoCon(
                SECRETO,
                builder ->
                        builder.subject("7")
                                .claim("rol", "DONANTE_HUMANO")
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
