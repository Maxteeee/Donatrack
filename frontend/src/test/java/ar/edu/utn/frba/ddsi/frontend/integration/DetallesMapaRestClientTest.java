package ar.edu.utn.frba.ddsi.frontend.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.*;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class DetallesMapaRestClientTest {
    @Test
    void consultaEnLoteConTokenInternoYLeeBienes() {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        var cliente = new DonacionesRestClient(builder, "http://donaciones", "interno");
        server.expect(requestTo("http://donaciones/donaciones-segmentadas/detalles-mapa"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Internal-Token", "interno"))
                .andExpect(content().json("[10,11]"))
                .andRespond(
                        withSuccess(
                                "[{\"id\":10,\"bienes\":[{\"nombre\":\"Arroz\",\"descripcion\":\"Integral\",\"cantidad\":2.5,\"unidad\":\"KILOGRAMOS\"}]}]",
                                MediaType.APPLICATION_JSON));
        var resultado = cliente.obtenerDetallesMapa(List.of(10L, 11L));
        assertEquals(2.5, resultado.getFirst().bienes().getFirst().cantidad());
        assertEquals("KILOGRAMOS", resultado.getFirst().bienes().getFirst().unidad());
        server.verify();
    }
}
