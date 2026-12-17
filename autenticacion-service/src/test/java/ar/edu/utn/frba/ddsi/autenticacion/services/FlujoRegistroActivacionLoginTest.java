package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties = "management.endpoint.health.probes.enabled=true")
@AutoConfigureMockMvc
class FlujoRegistroActivacionLoginTest {

    private static final String CONTRASENA = "contrasena123";
    private static final String TOKEN_INTERNO = "auth-internal-test-secret";

    @Test
    void livenessPublicoSinExponerLosDemasEndpoints() throws Exception {
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
        mockMvc.perform(get("/actuator/health")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    private String emailUnico() {
        return "flujo-" + UUID.randomUUID() + "@donatrack.com";
    }

    private JsonNode body(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private long registrar(String email) throws Exception {
        MvcResult result =
                mockMvc.perform(
                                post("/auth/registro")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"email":"%s","contrasena":"%s","rol":"DONANTE_HUMANO"}
                                                """
                                                        .formatted(email, CONTRASENA)))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.usuarioAuthId").isNumber())
                        .andReturn();

        return body(result).get("usuarioAuthId").asLong();
    }

    @Test
    void elRegistroDevuelveElUsuarioAuthIdYDejaElUsuarioPendiente() throws Exception {
        long id = registrar(emailUnico());

        assertTrue(id > 0);
    }

    @Test
    void noSePuedeLoguearUnUsuarioPendiente() throws Exception {
        String email = emailUnico();
        registrar(email);

        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","contrasena":"%s"}
                                        """
                                                .formatted(email, CONTRASENA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void emailDuplicadoEsRechazado() throws Exception {
        String email = emailUnico();
        registrar(email);

        mockMvc.perform(
                        post("/auth/registro")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","contrasena":"%s","rol":"DONANTE_HUMANO"}
                                        """
                                                .formatted(email, CONTRASENA)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void laActivacionInternaHabilitaElLoginYDevuelveRolYPermisos() throws Exception {
        String email = emailUnico();
        long id = registrar(email);

        mockMvc.perform(
                        patch("/auth/users/{id}/activar", id)
                                .header("X-Internal-Token", TOKEN_INTERNO))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").doesNotExist());

        MvcResult login =
                mockMvc.perform(
                                post("/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"email":"%s","contrasena":"%s"}
                                                """
                                                        .formatted(email, CONTRASENA)))
                        .andExpect(status().isOk())
                        .andReturn();

        JsonNode tokens = body(login);
        String accessToken = tokens.get("accessToken").asText();
        String refreshToken = tokens.get("refreshToken").asText();

        assertFalse(accessToken.isBlank());
        assertFalse(refreshToken.isBlank());

        mockMvc.perform(get("/auth/user").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.rol").value("DONANTE_HUMANO"))
                .andExpect(jsonPath("$.permisos[0]").value("GESTIONAR_DONACIONES"));
    }

    @Test
    void elRefreshRotaElTokenYInvalidaElAnterior() throws Exception {
        String email = emailUnico();
        long id = registrar(email);
        mockMvc.perform(
                patch("/auth/users/{id}/activar", id).header("X-Internal-Token", TOKEN_INTERNO));

        String refreshToken =
                body(mockMvc.perform(
                                        post("/auth/login")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"email":"%s","contrasena":"%s"}
                                                                """
                                                                .formatted(email, CONTRASENA)))
                                .andExpect(status().isOk())
                                .andReturn())
                        .get("refreshToken")
                        .asText();

        MvcResult refrescado =
                mockMvc.perform(
                                post("/auth/refresh")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"refreshToken":"%s"}
                                                """
                                                        .formatted(refreshToken)))
                        .andExpect(status().isOk())
                        .andReturn();

        assertNotEquals(refreshToken, body(refrescado).get("refreshToken").asText());

        mockMvc.perform(
                        post("/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"refreshToken":"%s"}
                                        """
                                                .formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elLogoutRevocaElRefreshToken() throws Exception {
        String email = emailUnico();
        long id = registrar(email);
        mockMvc.perform(
                patch("/auth/users/{id}/activar", id).header("X-Internal-Token", TOKEN_INTERNO));

        String refreshToken =
                body(mockMvc.perform(
                                        post("/auth/login")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"email":"%s","contrasena":"%s"}
                                                                """
                                                                .formatted(email, CONTRASENA)))
                                .andExpect(status().isOk())
                                .andReturn())
                        .get("refreshToken")
                        .asText();

        mockMvc.perform(
                        post("/auth/logout")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"refreshToken":"%s"}
                                        """
                                                .formatted(refreshToken)))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        post("/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"refreshToken":"%s"}
                                        """
                                                .formatted(refreshToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unAccessTokenNoSirveComoRefreshToken() throws Exception {
        String email = emailUnico();
        long id = registrar(email);
        mockMvc.perform(
                patch("/auth/users/{id}/activar", id).header("X-Internal-Token", TOKEN_INTERNO));

        String accessToken =
                body(mockMvc.perform(
                                        post("/auth/login")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"email":"%s","contrasena":"%s"}
                                                                """
                                                                .formatted(email, CONTRASENA)))
                                .andExpect(status().isOk())
                                .andReturn())
                        .get("accessToken")
                        .asText();

        mockMvc.perform(
                        post("/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"refreshToken":"%s"}
                                        """
                                                .formatted(accessToken)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getUserSinTokenDevuelveUnauthorized() throws Exception {
        mockMvc.perform(get("/auth/user")).andExpect(status().isUnauthorized());
    }

    @Test
    void laActivacionSinCredencialesDevuelveUnauthorized() throws Exception {
        long id = registrar(emailUnico());

        mockMvc.perform(patch("/auth/users/{id}/activar", id)).andExpect(status().isUnauthorized());
    }

    @Test
    void laEliminacionConTokenInternoBorraElUsuario() throws Exception {
        String email = emailUnico();
        long id = registrar(email);

        mockMvc.perform(delete("/auth/users/{id}", id).header("X-Internal-Token", TOKEN_INTERNO))
                .andExpect(status().isNoContent());

        mockMvc.perform(
                        patch("/auth/users/{id}/activar", id)
                                .header("X-Internal-Token", TOKEN_INTERNO))
                .andExpect(status().isNotFound());
    }

    @Test
    void elLoginDevuelveUnauthorizedConCredencialesFalsas() throws Exception {
        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"nadie@donatrack.com","contrasena":"%s"}
                                        """
                                                .formatted(CONTRASENA)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elLoginValidaElFormatoDelRequest() throws Exception {
        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"no-es-un-email","contrasena":"corta"}
                                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void laRecuperacionDevuelveUnToken() throws Exception {
        mockMvc.perform(
                        post("/auth/recuperar-password")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"alguien@donatrack.com"}
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenRecuperacion").isNotEmpty())
                .andExpect(jsonPath("$.expiraEn").isNotEmpty());
    }

    @Test
    void elSeederCreaElAdministradorYPuedeLoguearse() throws Exception {
        MvcResult login =
                mockMvc.perform(
                                post("/auth/login")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {"email":"admin-test@donatrack.com","contrasena":"admin-test-1234"}
                                                """))
                        .andExpect(status().isOk())
                        .andReturn();

        String accessToken = body(login).get("accessToken").asText();

        mockMvc.perform(get("/auth/user").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMINISTRADOR"));
    }

    @Test
    void elAdminPuedeActivarUsuariosSinTokenInterno() throws Exception {
        long id = registrar(emailUnico());

        String adminToken =
                body(mockMvc.perform(
                                        post("/auth/login")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"email":"admin-test@donatrack.com","contrasena":"admin-test-1234"}
                                                                """))
                                .andExpect(status().isOk())
                                .andReturn())
                        .get("accessToken")
                        .asText();

        mockMvc.perform(
                        patch("/auth/users/{id}/activar", id)
                                .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void unUsuarioNoAdminNoPuedeActivarUsuarios() throws Exception {
        String email = emailUnico();
        long id = registrar(email);
        mockMvc.perform(
                patch("/auth/users/{id}/activar", id).header("X-Internal-Token", TOKEN_INTERNO));

        String accessToken =
                body(mockMvc.perform(
                                        post("/auth/login")
                                                .contentType(MediaType.APPLICATION_JSON)
                                                .content(
                                                        """
                                                                {"email":"%s","contrasena":"%s"}
                                                                """
                                                                .formatted(email, CONTRASENA)))
                                .andExpect(status().isOk())
                                .andReturn())
                        .get("accessToken")
                        .asText();

        long otroId = registrar(emailUnico());

        mockMvc.perform(
                        patch("/auth/users/{id}/activar", otroId)
                                .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }
}
