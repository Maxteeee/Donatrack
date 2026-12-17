package ar.edu.utn.frba.ddsi.autenticacion.services;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.EstadoUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.enums.RolUsuario;
import ar.edu.utn.frba.ddsi.autenticacion.repositories.UsuariosRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

/**
 * Un donante importado entra con la contraseña temporal compartida y la reemplaza por una propia.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CambioContrasenaTest {

    private static final String TEMPORAL = "Donatrack2026";
    private static final String NUEVA = "MiClavePropia1";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UsuariosRepository usuarios;
    @Autowired private PasswordEncoder passwordEncoder;

    private String email;

    @BeforeEach
    void crearCuentaImportada() {
        email = "importado-" + UUID.randomUUID() + "@donatrack.com";
        usuarios.guardar(
                new Usuario(
                        email,
                        passwordEncoder.encode(TEMPORAL),
                        RolUsuario.DONANTE_HUMANO,
                        EstadoUsuario.ACTIVO));
    }

    private ResultActions login(String contrasena) throws Exception {
        return mockMvc.perform(
                post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"email":"%s","contrasena":"%s"}
                                """
                                        .formatted(email, contrasena)));
    }

    private String accessToken() throws Exception {
        String respuesta =
                login(TEMPORAL)
                        .andExpect(status().isOk())
                        .andReturn()
                        .getResponse()
                        .getContentAsString();
        return objectMapper.readTree(respuesta).get("accessToken").asString();
    }

    private ResultActions cambiar(String token, String actual, String nueva) throws Exception {
        var pedido =
                patch("/auth/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {"contrasenaActual":"%s","contrasenaNueva":"%s"}
                                """
                                        .formatted(actual, nueva));
        if (token != null) pedido.header("Authorization", "Bearer " + token);
        return mockMvc.perform(pedido);
    }

    @Test
    void conLaContrasenaActualLaReemplazaYLaTemporalDejaDeServir() throws Exception {
        cambiar(accessToken(), TEMPORAL, NUEVA).andExpect(status().isNoContent());

        login(NUEVA).andExpect(status().isOk());
        login(TEMPORAL).andExpect(status().isUnauthorized());
    }

    @Test
    void contrasenaActualIncorrectaSeRechazaSinCerrarLaSesionNiCambiarNada() throws Exception {
        cambiar(accessToken(), "otraCualquiera", NUEVA)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("La contraseña actual no es correcta"));

        login(TEMPORAL).andExpect(status().isOk());
    }

    @Test
    void laNuevaTieneQueSerDistintaYTenerAlMenosOchoCaracteres() throws Exception {
        String token = accessToken();
        cambiar(token, TEMPORAL, TEMPORAL).andExpect(status().isUnprocessableEntity());
        cambiar(token, TEMPORAL, "corta").andExpect(status().isBadRequest());

        login(TEMPORAL).andExpect(status().isOk());
    }

    @Test
    void sinSesionNoSePuedeCambiar() throws Exception {
        cambiar(null, TEMPORAL, NUEVA).andExpect(status().isUnauthorized());
    }
}
