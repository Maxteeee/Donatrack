package ar.edu.utn.frba.ddsi.notificaciones.config;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.notificaciones.controllers.ContactoController;
import ar.edu.utn.frba.ddsi.notificaciones.controllers.NotificadorController;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificadorService;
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

@WebMvcTest(
        controllers = {
            ar.edu.utn.frba.ddsi.notificaciones.controllers.ContactosLoteController.class,
            NotificadorController.class,
            ContactoController.class
        },
        properties = {
            "app.jwt.secret=notificaciones-test-secret-bien-largo-1234567890",
            "app.auth.internal-token=notificaciones-test-internal-token"
        })
@Import(SecurityConfig.class)
class NotificacionesSecurityTest {

    private static final String SECRETO = "notificaciones-test-secret-bien-largo-1234567890";
    private static final String SECRETO_DESACTUALIZADO = "otro-secreto-completamente-distinto-0000";
    private static final String TOKEN_INTERNO = "notificaciones-test-internal-token";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private NotificadorService notificadorService;

    @MockitoBean
    private ar.edu.utn.frba.ddsi.notificaciones.services.ContactosLoteService loteService;

    @Test
    void loteExigeTokenInternoOAdministrador() throws Exception {
        String body = "[]";
        mockMvc.perform(
                        post("/contactos/lote")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(
                        post("/contactos/lote")
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk());
        mockMvc.perform(
                        post("/contactos/lote")
                                .header(
                                        "Authorization",
                                        "Bearer "
                                                + tokenFirmadoCon(
                                                        SECRETO,
                                                        b ->
                                                                b.subject("1")
                                                                        .claim(
                                                                                "rol",
                                                                                "DONANTE_HUMANO")
                                                                        .expiration(
                                                                                new Date(
                                                                                        System
                                                                                                        .currentTimeMillis()
                                                                                                + 60000))))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void sinTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/notificaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"destinatarioTipo\":\"DONANTE\",\"destinatarioId\":1,\"tipo\":\"ASIGNADA\",\"titulo\":\"Aviso\",\"mensaje\":\"hola\",\"fechaEmision\":\"2026-01-01T00:00:00Z\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void conTokenExpiradoResponde401() throws Exception {
        String expirado =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                        .expiration(new Date(System.currentTimeMillis() - 60_000)));

        enviarNotificacionConToken(expirado).andExpect(status().isUnauthorized());
    }

    @Test
    void conSecretoDistintoResponde401() throws Exception {
        String firmadoPorOtro =
                tokenFirmadoCon(
                        SECRETO_DESACTUALIZADO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        enviarNotificacionConToken(firmadoPorOtro).andExpect(status().isUnauthorized());
    }

    @Test
    void conRefreshTokenResponde401() throws Exception {
        String refresh =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("type", "refresh")
                                        .claim("jti", "abc-123")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        enviarNotificacionConToken(refresh).andExpect(status().isUnauthorized());
    }

    @Test
    void conRolDonanteResponde403() throws Exception {
        String donante =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("7")
                                        .claim("rol", "DONANTE_HUMANO")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        enviarNotificacionConToken(donante).andExpect(status().isForbidden());
    }

    @Test
    void conInternalTokenResponde200() throws Exception {
        mockMvc.perform(
                        post("/notificaciones")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"destinatarioTipo\":\"DONANTE\",\"destinatarioId\":1,\"tipo\":\"ASIGNADA\",\"titulo\":\"Aviso\",\"mensaje\":\"hola\",\"fechaEmision\":\"2026-01-01T00:00:00Z\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void conRolAdministradorResponde200() throws Exception {
        String admin =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        enviarNotificacionConToken(admin).andExpect(status().isOk());
    }

    @Test
    void listarContactosConTokenValidoResponde200() throws Exception {
        when(notificadorService.listarContactos()).thenReturn(List.of());

        String donante =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("7")
                                        .claim("rol", "DONANTE_HUMANO")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/contactos").header("Authorization", "Bearer " + donante))
                .andExpect(status().isOk());
    }

    @Test
    void listarContactosSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/contactos")).andExpect(status().isUnauthorized());
    }

    private org.springframework.test.web.servlet.ResultActions enviarNotificacionConToken(
            String token) throws Exception {
        return mockMvc.perform(
                post("/notificaciones")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"destinatarioTipo\":\"DONANTE\",\"destinatarioId\":1,\"tipo\":\"ASIGNADA\",\"titulo\":\"Aviso\",\"mensaje\":\"hola\",\"fechaEmision\":\"2026-01-01T00:00:00Z\"}"));
    }

    private String tokenFirmadoCon(
            String secretoDeFirma, java.util.function.Consumer<io.jsonwebtoken.JwtBuilder> claims) {
        SecretKey key = Keys.hmacShaKeyFor(secretoDeFirma.getBytes(StandardCharsets.UTF_8));
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder().signWith(key);
        claims.accept(builder);
        return builder.compact();
    }
}
