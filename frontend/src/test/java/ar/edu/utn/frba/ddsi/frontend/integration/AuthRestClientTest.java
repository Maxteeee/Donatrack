package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

import ar.edu.utn.frba.ddsi.frontend.models.dto.LoginFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroTemporalResponseDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.RolUsuario;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class AuthRestClientTest {

    private static final String BASE_URL = "http://localhost:8085";
    private static final String TOKEN_INTERNO = "token-interno";

    @Test
    void daDeBajaLaCuentaRecienCreadaConElTokenInterno() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        server.expect(once(), requestTo(BASE_URL + "/auth/users/4"))
                .andExpect(method(HttpMethod.DELETE))
                .andExpect(header("X-Internal-Token", TOKEN_INTERNO))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));

        assertDoesNotThrow(() -> client.darDeBaja(4L));

        server.verify();
    }

    @Test
    void laBajaEsIdempotenteSiLaCuentaYaFueDadaDeBajaPorDonaciones() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        server.expect(once(), requestTo(BASE_URL + "/auth/users/4"))
                .andExpect(method(HttpMethod.DELETE))
                .andRespond(
                        withStatus(HttpStatus.NOT_FOUND)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        "{\"error\":\"not_found\",\"message\":\"No se encontro un"
                                                + " usuario con ese id\"}"));

        assertDoesNotThrow(() -> client.darDeBaja(4L));

        server.verify();
    }

    @Test
    void noLlamaAlServicioDeAutenticacionSinIdDeCuenta() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        assertDoesNotThrow(() -> client.darDeBaja(null));

        server.verify();
    }

    @Test
    void creaLaCuentaConContrasenaTemporalUsandoElTokenInterno() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        server.expect(once(), requestTo(BASE_URL + "/auth/users"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", TOKEN_INTERNO))
                .andRespond(
                        withStatus(HttpStatus.CREATED)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        "{\"usuarioAuthId\":7,\"contrasenaTemporal\":\"Tmp-A1b2C3d4\"}"));

        RegistroTemporalResponseDTO respuesta =
                client.registrarConContrasenaTemporal("ana@example.com", RolUsuario.DONANTE_HUMANO);

        assertEquals(7L, respuesta.usuarioAuthId());
        assertEquals("Tmp-A1b2C3d4", respuesta.contrasenaTemporal());
        server.verify();
    }

    @Test
    void propagaElMensajeDeAutenticacionCuandoElCorreoYaEstaRegistrado() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        server.expect(once(), requestTo(BASE_URL + "/auth/users"))
                .andRespond(
                        withStatus(HttpStatus.CONFLICT)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        "{\"error\":\"business_rule\",\"message\":\"Ya existe un"
                                                + " usuario registrado con ese correo\"}"));

        AuthIntegrationException error =
                assertThrows(
                        AuthIntegrationException.class,
                        () ->
                                client.registrarConContrasenaTemporal(
                                        "ana@example.com", RolUsuario.DONANTE_HUMANO));

        assertTrue(error.getMessage().contains("Ya existe un usuario registrado"));
    }

    @Test
    void propagaElMensajeDelGatewayCuandoSeExcedeElLimiteDelLogin() {
        RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        AuthRestClient client = cliente(builder);

        server.expect(once(), requestTo(BASE_URL + "/auth/login"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        withStatus(HttpStatus.TOO_MANY_REQUESTS)
                                .contentType(MediaType.APPLICATION_JSON)
                                .body(
                                        "{\"error\":\"rate_limit_exceeded\",\"message\":\"Demasiadas"
                                                + " solicitudes. Esperá unos segundos y volvé a"
                                                + " intentar.\"}"));

        LoginFormDTO form = new LoginFormDTO();
        form.setEmail("ana@example.com");
        form.setContrasenia("secreta");

        AuthIntegrationException error =
                assertThrows(AuthIntegrationException.class, () -> client.iniciarSesion(form));

        assertTrue(error.getMessage().contains("Demasiadas solicitudes"));
        server.verify();
    }

    @Test
    void cambiaLaContrasenaConElTokenDeLaSesionYMuestraElMotivoDelRechazo() {
        var request = new org.springframework.mock.web.MockHttpServletRequest();
        request.getSession(true)
                .setAttribute(
                        ar.edu.utn.frba.ddsi.frontend.config.SessionConstants.ACCESS_TOKEN,
                        "token-de-sesion");
        org.springframework.web.context.request.RequestContextHolder.setRequestAttributes(
                new org.springframework.web.context.request.ServletRequestAttributes(request));
        try {
            RestClient.Builder builder = RestClient.builder().baseUrl(BASE_URL);
            MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
            AuthRestClient client = cliente(builder);

            server.expect(once(), requestTo(BASE_URL + "/auth/password"))
                    .andExpect(method(HttpMethod.PATCH))
                    .andExpect(header("Authorization", "Bearer token-de-sesion"))
                    .andExpect(
                            org.springframework.test.web.client.match.MockRestRequestMatchers
                                    .content()
                                    .json(
                                            "{\"contrasenaActual\":\"Temporal2026\","
                                                    + "\"contrasenaNueva\":\"MiClave1234\"}"))
                    .andRespond(withStatus(HttpStatus.NO_CONTENT));
            server.expect(once(), requestTo(BASE_URL + "/auth/password"))
                    .andRespond(
                            withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .body(
                                            "{\"error\":\"business_rule_violation\","
                                                    + "\"message\":\"La contraseña actual no es"
                                                    + " correcta\"}"));

            assertDoesNotThrow(() -> client.cambiarContrasenia("Temporal2026", "MiClave1234"));
            AuthIntegrationException error =
                    assertThrows(
                            AuthIntegrationException.class,
                            () -> client.cambiarContrasenia("otra", "MiClave1234"));

            assertEquals("La contraseña actual no es correcta", error.getMessage());
            server.verify();
        } finally {
            org.springframework.web.context.request.RequestContextHolder.resetRequestAttributes();
        }
    }

    private AuthRestClient cliente(RestClient.Builder builder) {
        return new AuthRestClient(builder.build(), TOKEN_INTERNO);
    }
}
