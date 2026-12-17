package ar.edu.utn.frba.ddsi.incentivos.config;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.incentivos.controllers.GeneradorRankingController;
import ar.edu.utn.frba.ddsi.incentivos.controllers.HealthcheckController;
import ar.edu.utn.frba.ddsi.incentivos.controllers.MisionController;
import ar.edu.utn.frba.ddsi.incentivos.controllers.PerfilController;
import ar.edu.utn.frba.ddsi.incentivos.services.GeneradorRankingService;
import ar.edu.utn.frba.ddsi.incentivos.services.IncentivosResumenService;
import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import ar.edu.utn.frba.ddsi.incentivos.services.PerfilService;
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
            ar.edu.utn.frba.ddsi.incentivos.controllers.PerfilesLoteController.class,
            PerfilController.class,
            GeneradorRankingController.class,
            MisionController.class,
            HealthcheckController.class
        },
        properties = {
            "app.jwt.secret=incentivos-test-secret-bien-largo-1234567890",
            "app.auth.internal-token=incentivos-test-internal-token"
        })
@Import(SecurityConfig.class)
class IncentivosSecurityTest {

    private static final String SECRETO = "incentivos-test-secret-bien-largo-1234567890";
    private static final String SECRETO_DESACTUALIZADO = "otro-secreto-completamente-distinto-0000";
    private static final String TOKEN_INTERNO = "incentivos-test-internal-token";
    private static final String PERFIL_REQUEST = "{\"donanteId\":7,\"nombre\":\"Ana\"}";

    @Autowired private MockMvc mockMvc;

    @MockitoBean private PerfilService perfilService;
    @MockitoBean private GeneradorRankingService generadorRankingService;
    @MockitoBean private IncentivosResumenService incentivosResumenService;
    @MockitoBean private MisionService misionService;

    @MockitoBean private ar.edu.utn.frba.ddsi.incentivos.services.PerfilesLoteService loteService;

    @Test
    void loteExigeTokenInternoOAdministrador() throws Exception {
        String body = "[]";
        mockMvc.perform(
                        post("/perfiles/lote")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(
                        post("/perfiles/lote")
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isOk());
        mockMvc.perform(
                        post("/perfiles/lote")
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
    void healthSinTokenResponde200() throws Exception {
        mockMvc.perform(get("/health")).andExpect(status().isOk());
    }

    @Test
    void perfilSinTokenResponde401() throws Exception {
        mockMvc.perform(get("/incentivos/perfil/7")).andExpect(status().isUnauthorized());
    }

    @Test
    void perfilConTokenExpiradoResponde401() throws Exception {
        String expirado =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                                        .expiration(new Date(System.currentTimeMillis() - 60_000)));

        mockMvc.perform(get("/incentivos/perfil/7").header("Authorization", "Bearer " + expirado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilConSecretoDistintoResponde401() throws Exception {
        String firmadoPorOtro =
                tokenFirmadoCon(
                        SECRETO_DESACTUALIZADO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(
                        get("/incentivos/perfil/7")
                                .header("Authorization", "Bearer " + firmadoPorOtro))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void perfilConRefreshTokenResponde401() throws Exception {
        String refresh =
                tokenFirmadoCon(
                        SECRETO,
                        builder ->
                                builder.subject("1")
                                        .claim("rol", "ADMINISTRADOR")
                                        .claim("type", "refresh")
                                        .claim("jti", "abc-123")
                                        .expiration(new Date(System.currentTimeMillis() + 60_000)));

        mockMvc.perform(get("/incentivos/perfil/7").header("Authorization", "Bearer " + refresh))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearPerfilConInternalTokenResponde200() throws Exception {
        mockMvc.perform(
                        post("/incentivos/perfil")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(PERFIL_REQUEST))
                .andExpect(status().isOk());
    }

    @Test
    void crearPerfilConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/incentivos/perfil")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(PERFIL_REQUEST))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearPerfilConTokenAdminResponde200() throws Exception {
        mockMvc.perform(
                        post("/incentivos/perfil")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(PERFIL_REQUEST))
                .andExpect(status().isOk());
    }

    @Test
    void perfilConTokenDonanteResponde200() throws Exception {
        mockMvc.perform(
                        get("/incentivos/perfil/7")
                                .header("Authorization", "Bearer " + tokenDonante()))
                .andExpect(status().isOk());
    }

    @Test
    void persistirRankingConTokenAdminResponde200() throws Exception {
        mockMvc.perform(
                        post("/api/ranking/persistir")
                                .header("Authorization", "Bearer " + tokenAdmin())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[]"))
                .andExpect(status().isOk());
    }

    @Test
    void persistirRankingConTokenDonanteResponde403() throws Exception {
        mockMvc.perform(
                        post("/api/ranking/persistir")
                                .header("Authorization", "Bearer " + tokenDonante())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("[]"))
                .andExpect(status().isForbidden());
    }

    @Test
    void crearMisionConSoloInternalTokenResponde401() throws Exception {
        mockMvc.perform(
                        post("/api/misiones")
                                .header(
                                        InternalTokenOrAdminAuthorizationManager.HEADER,
                                        TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"titulo\":\"Mision\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void eliminarMisionConTokenAdminResponde204() throws Exception {
        mockMvc.perform(delete("/api/misiones/1").header("Authorization", "Bearer " + tokenAdmin()))
                .andExpect(status().isNoContent());
    }

    @Test
    void listarMisionesConTokenDonanteResponde200() throws Exception {
        when(misionService.obtenerTodasLasMisiones()).thenReturn(List.of());

        mockMvc.perform(get("/api/misiones").header("Authorization", "Bearer " + tokenDonante()))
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

    private String tokenFirmadoCon(
            String secretoDeFirma, java.util.function.Consumer<io.jsonwebtoken.JwtBuilder> claims) {
        SecretKey key = Keys.hmacShaKeyFor(secretoDeFirma.getBytes(StandardCharsets.UTF_8));
        io.jsonwebtoken.JwtBuilder builder = Jwts.builder().signWith(key);
        claims.accept(builder);
        return builder.compact();
    }
}
