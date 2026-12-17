package ar.edu.utn.frba.ddsi.donaciones.clients;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.utn.frba.ddsi.donaciones.config.RestClientConfig;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class AutenticacionRestAdapterTest {

    @Test
    void activarUsuarioEnvíaPatchConLaRequestFactoryDelBean() throws IOException {
        var metodo = new AtomicReference<String>();
        var uri = new AtomicReference<String>();
        var token = new AtomicReference<String>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(
                "/auth/users/27/activar",
                exchange -> {
                    metodo.set(exchange.getRequestMethod());
                    uri.set(exchange.getRequestURI().toString());
                    token.set(exchange.getRequestHeaders().getFirst("X-Internal-Token"));
                    exchange.sendResponseHeaders(200, -1);
                    exchange.close();
                });
        server.start();
        try {
            var adapter = new AutenticacionRestAdapter(new RestClientConfig().restTemplate());
            ReflectionTestUtils.setField(
                    adapter, "baseUrl", "http://127.0.0.1:" + server.getAddress().getPort());
            ReflectionTestUtils.setField(adapter, "internalToken", "token-interno");

            adapter.activarUsuario(27L);

            assertEquals("PATCH", metodo.get());
            assertEquals("/auth/users/27/activar", uri.get());
            assertEquals("token-interno", token.get());
        } finally {
            server.stop(0);
        }
    }
}
