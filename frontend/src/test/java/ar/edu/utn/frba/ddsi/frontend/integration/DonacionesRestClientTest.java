package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import ar.edu.utn.frba.ddsi.frontend.models.dto.CategoriaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.DonacionRecienteDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EstadisticasDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RegistroDonanteJuridicoFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.RepresentanteFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SubcategoriaFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoDonacion;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DonacionesRestClientTest {

    @Test
    void consultaDonacionesDelDonanteYMapeaEstadosYDestino() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/donantes/1/donaciones"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":10,"descripcion":"Abrigos","categoria":"Ropa","estado":"EnTraslado","entidadDestino":"Fundación Sur","fecha":"2026-07-02"},
                         {"id":11,"descripcion":"Abrigos","categoria":"Ropa","estado":"Vencida","entidadDestino":null,"fecha":"2026-07-02"}]
                        """,
                                MediaType.APPLICATION_JSON));

        List<DonacionDTO> resultado = client.obtenerDonacionesPorDonante(1L);

        assertEquals(2, resultado.size());
        assertEquals(
                new DonacionDTO(
                        10L,
                        "Abrigos",
                        "Ropa",
                        EstadoDonacion.EN_CAMINO,
                        "Fundación Sur",
                        LocalDate.of(2026, 7, 2)),
                resultado.get(0));
        assertEquals(EstadoDonacion.VENCIDA, resultado.get(1).estado());
        assertEquals("Sin asignar", resultado.get(1).entidadDestino());
        server.verify();
    }

    @Test
    void consultaDestacadasYActualizaSeleccion() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(requestTo("http://localhost:8080/donaciones/destacadas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                "[{\"id\":5,\"titulo\":\"Abrigos\",\"categoria\":\"Ropa\",\"entidad\":\"Comedor\",\"fecha\":\"2026-10-23\"}]",
                                MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://localhost:8080/donaciones-segmentadas/5/destacada"))
                .andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"esDestacada\":true}"))
                .andRespond(withStatus(HttpStatus.NO_CONTENT));
        assertEquals("23/10/2026", client.obtenerDonacionesDestacadas().getFirst().fecha());
        client.actualizarDestacada(5L, true);
        server.verify();
    }

    @Test
    void consultaLasEstadisticasGenerales() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/estadisticas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                "{\"totalDonaciones\":3857,\"totalEntidades\":85}",
                                MediaType.APPLICATION_JSON));

        EstadisticasDTO estadisticas = client.obtenerEstadisticas();

        assertEquals(3857, estadisticas.totalDonaciones());
        assertEquals(85, estadisticas.totalEntidades());
        server.verify();
    }

    @Test
    void consultaLasDonacionesRecientesYFormateaLaFecha() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/donaciones/recientes?limite=10"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":5,"titulo":"Ropa de invierno para niños","categoria":"Ropa","entidad":"Fundación Los Pinos","fecha":"2026-07-02"},
                         {"id":6,"titulo":"Alimentos no perecederos","categoria":"Alimentos","entidad":null,"fecha":"2026-06-30"}]
                        """,
                                MediaType.APPLICATION_JSON));

        List<DonacionRecienteDTO> recientes = client.obtenerDonacionesRecientes();

        assertEquals(
                List.of(
                        new DonacionRecienteDTO(
                                "Ropa de invierno para niños",
                                "Ropa",
                                "Fundación Los Pinos",
                                "02/07/2026"),
                        new DonacionRecienteDTO(
                                "Alimentos no perecederos",
                                "Alimentos",
                                "Sin asignar",
                                "30/06/2026")),
                recientes);
        server.verify();
    }

    @Test
    void creaElDonanteHumanoDelRegistroConElTokenInternoYLaCuentaVinculada() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client =
                new DonacionesRestClient(builder, "http://localhost:8080", "token-interno");
        server.expect(once(), requestTo("http://localhost:8080/donantes/humanos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "token-interno"))
                .andExpect(
                        content()
                                .json(
                                        """
                                        {"tipoDocumento":"DNI","documento":"30123456","nombre":"Ana","apellido":"Pérez","fechaNacimiento":"1990-05-12","genero":"FEMININO","mediosDeContacto":[{"tipo":"EMAIL","valor":"ana@example.com","esDefault":true},{"tipo":"TELEFONO","valor":"1140000000","esDefault":false}],"direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"},"usuarioAuthId":77}
                                        """))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.crearDonanteHumanoDesdeRegistro(registroHumano(), 77L);

        server.verify();
    }

    @Test
    void creaElDonanteJuridicoDelRegistroVinculandoLaCuentaAlRepresentanteConEseCorreo() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client =
                new DonacionesRestClient(builder, "http://localhost:8080", "token-interno");
        server.expect(once(), requestTo("http://localhost:8080/donantes/juridicos"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "token-interno"))
                .andExpect(
                        content()
                                .json(
                                        """
                                        {"tipoDocumento":"CUIT","documento":"30-71012345-9","razonSocial":"Fundación Prueba","rubro":"Educación","tipoJuridico":"ONG","mediosDeContacto":[{"tipo":"EMAIL","valor":"ong@example.com","esDefault":true}],"representantes":[{"mediosDeContacto":[{"tipo":"EMAIL","valor":"rep1@example.com","esDefault":true}]},{"mediosDeContacto":[{"tipo":"EMAIL","valor":"rep2@example.com","esDefault":true},{"tipo":"TELEFONO","valor":"1150000000","esDefault":false}],"usuarioAuthId":88}],"direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"}}
                                        """))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.crearDonanteJuridicoDesdeRegistro(registroJuridico(), "REP2@example.com", 88L);

        server.verify();
    }

    @Test
    void resuelveElIdDelDonantePorUsuarioAuth() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/donantes/por-usuario-auth/77"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                                {"atributosBase":{"id":42,"tipoDocumento":"DNI","documento":"30123456",
                                  "mediosDeContacto":[{"tipo":"EMAIL","valor":"ana@example.com","esDefault":true}]},
                                 "nombre":"Ana","apellido":"Pérez","edad":36,"genero":"FEMININO",
                                 "direccion":{"calle":"Av. Siempre Viva","altura":"742","ciudad":"Springfield","provincia":"Buenos Aires"}}
                                """,
                                MediaType.APPLICATION_JSON));

        assertEquals(Optional.of(42L), client.obtenerIdDonantePorUsuarioAuth(77L));

        server.verify();
    }

    @Test
    void resuelveElIdDelDonanteJuridicoPorUsuarioAuth() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/donantes/por-usuario-auth/88"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                                {"atributosBase":{"id":43,"tipoDocumento":"CUIT","documento":"30-71012345-9",
                                  "mediosDeContacto":[]},
                                 "razonSocial":"Fundación Prueba","rubro":null,"tipoJuridico":"ONG","representantes":[]}
                                """,
                                MediaType.APPLICATION_JSON));

        assertEquals(Optional.of(43L), client.obtenerIdDonantePorUsuarioAuth(88L));

        server.verify();
    }

    @Test
    void devuelveVacioSiElUsuarioTodaviaNoTienePerfilDeDonante() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/donantes/por-usuario-auth/99"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertEquals(Optional.empty(), client.obtenerIdDonantePorUsuarioAuth(99L));

        server.verify();
    }

    @Test
    void consultaElCatalogoDeCategorias() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/categorias?size=200"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                                {"content":[{"id":1,"nombre":"Alimentos"},{"id":2,"nombre":"Higiene"}]}
                                """,
                                MediaType.APPLICATION_JSON));

        assertEquals(
                List.of(new CategoriaDTO(1L, "Alimentos"), new CategoriaDTO(2L, "Higiene")),
                client.obtenerCategorias());
        server.verify();
    }

    @Test
    void creaUnaCategoria() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/categorias"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"nombre\":\"Higiene\"}"))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.crearCategoria("Higiene");

        server.verify();
    }

    @Test
    void renombraUnaCategoriaConPut() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/categorias/2"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(content().json("{\"nombre\":\"Limpieza\"}"))
                .andRespond(
                        withSuccess(
                                "{\"id\":2,\"nombre\":\"Limpieza\"}", MediaType.APPLICATION_JSON));

        client.actualizarCategoria(2L, "Limpieza");

        server.verify();
    }

    @Test
    void creaUnaSubcategoriaConSuCategoriaPadre() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/subcategorias"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(
                        content()
                                .json(
                                        """
                                        {"nombre":"Jabón","categoriaId":2,"tipo":"SIMPLE","unidad":"UNIDADES"}
                                        """))
                .andRespond(withStatus(HttpStatus.CREATED));

        client.crearSubcategoria(subcategoria("Jabón", 2L, "SIMPLE", "UNIDADES"));

        server.verify();
    }

    /**
     * La edición no manda la categoría padre: el servicio de donaciones conserva la que ya tenía la
     * subcategoría, para no descolgar las necesidades que ya la referencian.
     */
    @Test
    void alEditarUnaSubcategoriaNoViajaLaCategoriaPadre() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        DonacionesRestClient client = new DonacionesRestClient(builder, "http://localhost:8080");
        server.expect(once(), requestTo("http://localhost:8080/subcategorias/5"))
                .andExpect(method(HttpMethod.PUT))
                .andExpect(
                        content()
                                .json(
                                        """
                                        {"nombre":"Jabón de manos","tipo":"PERECEDERO","unidad":"UNIDADES"}
                                        """))
                .andRespond(
                        withSuccess(
                                """
                                {"id":5,"nombre":"Jabón de manos","categoriaId":2,"categoriaNombre":"Higiene","tipo":"PERECEDERO","unidad":"UNIDADES"}
                                """,
                                MediaType.APPLICATION_JSON));

        client.actualizarSubcategoria(
                5L, subcategoria("Jabón de manos", null, "PERECEDERO", "UNIDADES"));

        server.verify();
    }

    private SubcategoriaFormDTO subcategoria(
            String nombre, Long categoriaId, String tipo, String unidad) {
        SubcategoriaFormDTO form = new SubcategoriaFormDTO();
        form.setNombre(nombre);
        form.setCategoriaId(categoriaId);
        form.setTipo(tipo);
        form.setUnidad(unidad);
        return form;
    }

    private RegistroDonanteFormDTO registroHumano() {
        RegistroDonanteFormDTO form = new RegistroDonanteFormDTO();
        form.setTipoDocumento("DNI");
        form.setNumeroDocumento("30123456");
        form.setNombre("Ana");
        form.setApellido("Pérez");
        form.setFechaNacimiento(LocalDate.of(1990, 5, 12));
        form.setGenero("FEMININO");
        form.setEmail("ana@example.com");
        form.setTelefono("1140000000");
        form.setCalle("Av. Siempre Viva");
        form.setAltura("742");
        form.setCiudad("Springfield");
        form.setProvincia("Buenos Aires");
        form.setContrasenia("secreto123");
        form.setConfirmarContrasenia("secreto123");
        return form;
    }

    private RegistroDonanteJuridicoFormDTO registroJuridico() {
        RepresentanteFormDTO primerRepresentante = new RepresentanteFormDTO();
        primerRepresentante.setEmail("rep1@example.com");
        RepresentanteFormDTO segundoRepresentante = new RepresentanteFormDTO();
        segundoRepresentante.setEmail("rep2@example.com");
        segundoRepresentante.setTelefono("1150000000");

        RegistroDonanteJuridicoFormDTO form = new RegistroDonanteJuridicoFormDTO();
        form.setTipoJuridico("ONG");
        form.setRazonSocial("Fundación Prueba");
        form.setRubro("Educación");
        form.setTipoDocumento("CUIT");
        form.setNumeroDocumento("30-71012345-9");
        form.setEmail("ong@example.com");
        form.setCalle("Av. Siempre Viva");
        form.setAltura("742");
        form.setCiudad("Springfield");
        form.setProvincia("Buenos Aires");
        form.setContrasenia("secreto123");
        form.setConfirmarContrasenia("secreto123");
        form.setRepresentantes(List.of(primerRepresentante, segundoRepresentante));
        return form;
    }
}
