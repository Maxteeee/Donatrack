package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroEntidadBeneficiariaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RepresentanteFormDTO;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;

class EntidadesBeneficiariasRestClientTest {

    private MockRestServiceServer server;
    private EntidadesBeneficiariasRestClient client;

    @BeforeEach
    void preparar() {
        RestClient.Builder builder = RestClient.builder();
        server = MockRestServiceServer.bindTo(builder).build();
        client = new EntidadesBeneficiariasRestClient(builder, "http://localhost:8080");
    }

    @Test
    void consultaListadoGeneralYMapeaCategoriasYTotalSinLimiteDeInt() {
        server.expect(requestTo("http://localhost:8080/entidades-beneficiarias"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":7,"razonSocial":"Comedor Sur","donacionesTotales":3000000000,
                          "necesidadesActivas":[
                            {"id":10,"categoria":"Ropa","subcategoria":"Abrigos","descripcion":"Abrigos infantiles"},
                            {"id":11,"categoria":"Alimentos","subcategoria":"Arroz","descripcion":"Arroz"},
                            {"id":12,"categoria":"Ropa","subcategoria":"Calzado","descripcion":"Calzado"}]},
                         {"id":8,"razonSocial":"Otra entidad","donacionesTotales":0,"necesidadesActivas":[]}]
                        """,
                                MediaType.APPLICATION_JSON));

        var entidades = client.obtenerEntidadesBeneficiarias();

        assertEquals(2, entidades.size());
        assertEquals(3_000_000_000L, entidades.getFirst().donacionesTotales());
        assertEquals("Alimentos|Ropa", entidades.getFirst().categoriasFiltro());
        assertTrue(entidades.getLast().necesidadesActivas().isEmpty());
        server.verify();
    }

    @Test
    void detalleConsultaSoloLaEntidadElegidaSinDonanteId() {
        server.expect(
                        requestTo(
                                "http://localhost:8080/entidades-beneficiarias/7/necesidades-activas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        {"id":7,"razonSocial":"Comedor Sur","donacionesTotales":0,
                         "necesidadesActivas":[{"id":10,"categoria":"Alimentos","subcategoria":"Arroz","descripcion":"Arroz"}]}
                        """,
                                MediaType.APPLICATION_JSON));

        var entidad = client.obtenerEntidadBeneficiaria(7L);

        assertEquals(0, entidad.donacionesTotales());
        assertEquals(1, entidad.necesidadesActivas().size());
        assertEquals("Arroz", entidad.necesidadesActivas().getFirst().descripcion());
        server.verify();
    }

    @Test
    void listaVaciaEsUnaRespuestaValida() {
        server.expect(requestTo("http://localhost:8080/entidades-beneficiarias"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        assertTrue(client.obtenerEntidadesBeneficiarias().isEmpty());
        server.verify();
    }

    @Test
    void detalleInexistenteConserva404() {
        server.expect(
                        requestTo(
                                "http://localhost:8080/entidades-beneficiarias/99/necesidades-activas"))
                .andRespond(withResourceNotFound());
        var error =
                assertThrows(
                        ResponseStatusException.class,
                        () -> client.obtenerEntidadBeneficiaria(99L));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        server.verify();
    }

    @Test
    void falloBackendNoSeConvierteEnListaVaciaNiMock() {
        server.expect(requestTo("http://localhost:8080/entidades-beneficiarias"))
                .andRespond(withServerError());
        var error =
                assertThrows(ResponseStatusException.class, client::obtenerEntidadesBeneficiarias);
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void cuerpoAusenteNoSeConfundeConListaVacia() {
        server.expect(requestTo("http://localhost:8080/entidades-beneficiarias"))
                .andRespond(withNoContent());
        var error =
                assertThrows(ResponseStatusException.class, client::obtenerEntidadesBeneficiarias);
        assertEquals(HttpStatus.BAD_GATEWAY, error.getStatusCode());
        server.verify();
    }

    @Test
    void razonesSocialesConsultaCadaIdDistintoYMandaAlFondoLosQueFallan() {
        server.expect(once(), requestTo("http://localhost:8080/entidades-beneficiarias/7"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                "{\"id\":7,\"razonSocial\":\"Comedor Sur\",\"telefono\":null,\"representantes\":[]}",
                                MediaType.APPLICATION_JSON));
        server.expect(once(), requestTo("http://localhost:8080/entidades-beneficiarias/99"))
                .andRespond(withResourceNotFound());
        server.expect(once(), requestTo("http://localhost:8080/entidades-beneficiarias/8"))
                .andRespond(
                        withSuccess(
                                "{\"id\":8,\"razonSocial\":\"Otra entidad\"}",
                                MediaType.APPLICATION_JSON));

        Map<Long, String> razonesSociales = client.obtenerRazonesSociales(List.of(7L, 99L, 7L, 8L));

        assertEquals(Map.of(7L, "Comedor Sur", 8L, "Otra entidad"), razonesSociales);
        server.verify();
    }

    @Test
    void creaLaEntidadDelRegistroConElTokenInternoYVinculaLaCuentaAlRepresentanteConEseCorreo() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer serverConToken = MockRestServiceServer.bindTo(builder).build();
        EntidadesBeneficiariasRestClient clientConToken =
                new EntidadesBeneficiariasRestClient(
                        builder, "http://localhost:8080", "token-interno");
        serverConToken
                .expect(once(), requestTo("http://localhost:8080/entidades-beneficiarias"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "token-interno"))
                .andExpect(
                        content()
                                .json(
                                        """
                                        {"razonSocial":"Comedor Sur","direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"},"telefono":{"valor":"1140000000","tipo":"TELEFONO","esDefault":true},"representantes":[{"mediosDeContacto":[{"valor":"rep@example.com","tipo":"EMAIL","esDefault":true}]},{"usuarioAuthId":55,"mediosDeContacto":[{"valor":"comedor@example.com","tipo":"EMAIL","esDefault":true},{"valor":"1150000000","tipo":"TELEFONO","esDefault":false}]}],"tipo":"COMEDOR"}
                                        """))
                .andRespond(withStatus(HttpStatus.CREATED));

        clientConToken.crearEntidadBeneficiariaDesdeRegistro(registroEntidad(), 55L);

        serverConToken.verify();
    }

    @Test
    void resuelveElIdDeLaEntidadPorUsuarioAuth() {
        server.expect(
                        once(),
                        requestTo(
                                "http://localhost:8080/entidades-beneficiarias/por-usuario-auth/55"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                                {"id":7,"razonSocial":"Comedor Sur",
                                 "direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"},
                                 "telefono":{"valor":"1140000000","tipo":"TELEFONO","esDefault":true},
                                 "representantes":[{"mediosDeContacto":[{"valor":"rep@example.com","tipo":"EMAIL","esDefault":true}]}],
                                 "tipo":"COMEDOR","necesidades":[]}
                                """,
                                MediaType.APPLICATION_JSON));

        assertEquals(Optional.of(7L), client.obtenerIdEntidadPorUsuarioAuth(55L));

        server.verify();
    }

    @Test
    void devuelveVacioSiElUsuarioTodaviaNoTieneEntidad() {
        server.expect(
                        once(),
                        requestTo(
                                "http://localhost:8080/entidades-beneficiarias/por-usuario-auth/99"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withResourceNotFound());

        assertEquals(Optional.empty(), client.obtenerIdEntidadPorUsuarioAuth(99L));

        server.verify();
    }

    private RegistroEntidadBeneficiariaFormDTO registroEntidad() {
        RepresentanteFormDTO primerRepresentante = new RepresentanteFormDTO();
        primerRepresentante.setEmail("rep@example.com");
        RepresentanteFormDTO segundoRepresentante = new RepresentanteFormDTO();
        segundoRepresentante.setEmail("comedor@example.com");
        segundoRepresentante.setTelefono("1150000000");

        RegistroEntidadBeneficiariaFormDTO form = new RegistroEntidadBeneficiariaFormDTO();
        form.setRazonSocial("Comedor Sur");
        form.setTipo("COMEDOR");
        form.setCalle("Av. Siempre Viva");
        form.setAltura("742");
        form.setCiudad("Springfield");
        form.setProvincia("Buenos Aires");
        form.setTelefono("1140000000");
        form.setEmail("comedor@example.com");
        form.setContrasenia("secreto123");
        form.setConfirmarContrasenia("secreto123");
        form.setRepresentantes(List.of(primerRepresentante, segundoRepresentante));
        return form;
    }
}
