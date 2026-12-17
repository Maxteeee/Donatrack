package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

class LogisticaRestClientTest {

    @Test
    void finalizarRutaUsaPostConElIdDelCamion() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LogisticaRestClient client =
                new LogisticaRestClient(
                        builder,
                        "http://localhost:8083",
                        mock(EntidadesBeneficiariasRestClient.class));
        server.expect(once(), requestTo("http://localhost:8083/camiones/c1/finalizar-ruta"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(
                        org.springframework.test.web.client.response.MockRestResponseCreators
                                .withNoContent());
        client.finalizarRuta("c1");
        server.verify();
    }

    @Test
    void finalizarRutaPropagaElErrorDelBackend() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LogisticaRestClient client =
                new LogisticaRestClient(
                        builder,
                        "http://localhost:8083",
                        mock(EntidadesBeneficiariasRestClient.class));
        server.expect(once(), requestTo("http://localhost:8083/camiones/c1/finalizar-ruta"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withServerError());
        assertThrows(RestClientException.class, () -> client.finalizarRuta("c1"));
        server.verify();
    }

    @Test
    void consultaLasEntregadasYResuelveElNombreDeLaEntidad() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        EntidadesBeneficiariasRestClient entidades = mock(EntidadesBeneficiariasRestClient.class);
        when(entidades.obtenerRazonesSociales(any())).thenReturn(Map.of(7L, "Fundación Los Pinos"));
        LogisticaRestClient client =
                new LogisticaRestClient(builder, "http://localhost:8083", entidades);
        server.expect(once(), requestTo("http://localhost:8083/entregas/entregadas"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":1,"entidadId":7,"direccion":"Av. San Martín 4520, Buenos Aires","latitud":-34.6,"longitud":-58.4,
                          "fotos":["https://fotos.example/1.jpg"],"cantidadDonaciones":3,"donacionIds":[11,12,13]}]
                        """,
                                MediaType.APPLICATION_JSON));

        List<EntregaDTO> entregas = client.obtenerEntregasEntregadas();

        assertEquals(
                List.of(
                        new EntregaDTO(
                                "1",
                                "Fundación Los Pinos",
                                "Av. San Martín 4520, Buenos Aires",
                                List.of("https://fotos.example/1.jpg"),
                                3,
                                -34.6,
                                -58.4,
                                7L,
                                List.of(11L, 12L, 13L))),
                entregas);
        verify(entidades).obtenerRazonesSociales(List.of(7L));
        server.verify();
    }

    @Test
    void sinNombreResueltoUsaTextoDeRespaldoYCompletaLosNulos() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        EntidadesBeneficiariasRestClient entidades = mock(EntidadesBeneficiariasRestClient.class);
        when(entidades.obtenerRazonesSociales(any())).thenReturn(Map.of());
        LogisticaRestClient client =
                new LogisticaRestClient(builder, "http://localhost:8083", entidades);
        server.expect(once(), requestTo("http://localhost:8083/entregas/entregadas"))
                .andRespond(
                        withSuccess(
                                """
                        [{"id":2,"entidadId":9,"direccion":"Belgrano 830","latitud":null,"longitud":null,
                          "fotos":null,"cantidadDonaciones":null}]
                        """,
                                MediaType.APPLICATION_JSON));

        List<EntregaDTO> entregas = client.obtenerEntregasEntregadas();

        assertEquals(
                List.of(
                        new EntregaDTO(
                                "2",
                                "Entidad #9",
                                "Belgrano 830",
                                List.of(),
                                0,
                                null,
                                null,
                                9L,
                                List.of())),
                entregas);
        server.verify();
    }

    @Test
    void falloDelBackendNoSeConvierteEnListaVacia() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        LogisticaRestClient client =
                new LogisticaRestClient(
                        builder,
                        "http://localhost:8083",
                        mock(EntidadesBeneficiariasRestClient.class));
        server.expect(once(), requestTo("http://localhost:8083/entregas/entregadas"))
                .andRespond(withServerError());

        assertThrows(RestClientException.class, client::obtenerEntregasEntregadas);
        server.verify();
    }
}
