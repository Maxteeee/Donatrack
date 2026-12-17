package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Alta de una cuenta con contraseña generada por el servicio, que es el camino que usa el registro
 * de donors desde el panel de administración. La cuenta se crea PENDIENTE y solo puede iniciar
 * sesión después de que el Servicio de Donaciones confirme el alta del perfil y la active.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AltaConContrasenaTemporalTest {

    private static final String TOKEN_INTERNO = "auth-internal-test-secret";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuariosRepository usuarios;
    @Autowired private PasswordEncoder passwordEncoder;

    private String emailUnico() {
        return "temporal-" + UUID.randomUUID() + "@donatrack.com";
    }

    private JsonNode body(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private MvcResult crearCuenta(String email, String rol) throws Exception {
        return mockMvc.perform(
                        post("/auth/users")
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","rol":"%s"}
                                        """
                                                .formatted(email, rol)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioAuthId").isNumber())
                .andExpect(jsonPath("$.contrasenaTemporal").isString())
                .andReturn();
    }

    @Test
    void creaLaCuentaDevolviendoLaContrasenaTemporalYLaDejaPendiente() throws Exception {
        String email = emailUnico();
        JsonNode respuesta = body(crearCuenta(email, "DONANTE_HUMANO"));

        long id = respuesta.get("usuarioAuthId").asLong();
        String contrasenaTemporal = respuesta.get("contrasenaTemporal").asText();

        assertTrue(id > 0);
        assertTrue(contrasenaTemporal.length() >= 8);

        // PENDIENTE: sin la activación de donating no puede iniciar sesión.
        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","contrasena":"%s"}
                                        """
                                                .formatted(email, contrasenaTemporal)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void trasLaActivacionElTitularPuedeIniciarSesionConLaContrasenaTemporal() throws Exception {
        String email = emailUnico();
        JsonNode respuesta = body(crearCuenta(email, "DONANTE_HUMANO"));
        long id = respuesta.get("usuarioAuthId").asLong();
        String contrasenaTemporal = respuesta.get("contrasenaTemporal").asText();

        mockMvc.perform(
                        patch("/auth/users/{id}/activar", id)
                                .header("X-Internal-Token", TOKEN_INTERNO))
                .andExpect(status().isOk());

        mockMvc.perform(
                        post("/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","contrasena":"%s"}
                                        """
                                                .formatted(email, contrasenaTemporal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void laContrasenaSeGuardaHasheadaYNoEnClaro() throws Exception {
        String email = emailUnico();
        String contrasenaTemporal =
                body(crearCuenta(email, "DONANTE_HUMANO")).get("contrasenaTemporal").asText();

        Usuario usuario = usuarios.buscarPorEmail(email).orElseThrow();

        assertNotEquals(contrasenaTemporal, usuario.getContrasenaHasheada());
        assertTrue(passwordEncoder.matches(contrasenaTemporal, usuario.getContrasenaHasheada()));
    }

    @Test
    void noSePuedeCrearUnaCuentaConUnCorreoYaRegistrado() throws Exception {
        String email = emailUnico();
        crearCuenta(email, "DONANTE_HUMANO");

        mockMvc.perform(
                        post("/auth/users")
                                .header("X-Internal-Token", TOKEN_INTERNO)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","rol":"DONANTE_HUMANO"}
                                        """
                                                .formatted(email)))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void cadaCuentaRecibeUnaContrasenaTemporalDistinta() throws Exception {
        String una =
                body(crearCuenta(emailUnico(), "DONANTE_HUMANO"))
                        .get("contrasenaTemporal")
                        .asText();
        String otra =
                body(crearCuenta(emailUnico(), "DONANTE_HUMANO"))
                        .get("contrasenaTemporal")
                        .asText();

        assertNotEquals(una, otra);
    }

    @Test
    void sinTokenInternoNiSesionDeAdminNoSePuedeCrearLaCuenta() throws Exception {
        mockMvc.perform(
                        post("/auth/users")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {"email":"%s","rol":"DONANTE_HUMANO"}
                                        """
                                                .formatted(emailUnico())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elGeneradorEvitaCaracteresQueSeConfundenAlTranscribirlos() {
        GeneradorContrasenaTemporal generador = new GeneradorContrasenaTemporal();

        for (int i = 0; i < 500; i++) {
            String contrasena = generador.generar();

            assertEquals(
                    12, contrasena.length(), "Largo fijo para no perder caracteres al anotarla");
            assertTrue(contrasena.matches(".*[a-z].*"), "Debe tener minúsculas");
            assertTrue(contrasena.matches(".*[A-Z].*"), "Debe tener mayúsculas");
            assertTrue(contrasena.matches(".*[0-9].*"), "Debe tener dígitos");
            for (char c : contrasena.toCharArray()) {
                assertFalse("0O1lI".indexOf(c) >= 0, "No debe incluir caracteres ambiguos: " + c);
            }
        }
    }
}
