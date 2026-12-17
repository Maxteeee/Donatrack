package ar.edu.utn.frba.ddsi.discovery;

import static org.assertj.core.api.Assertions.fail;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

final class DiscoveryTestSupport {

    static final String PROVIDER = "provider-service";
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    private DiscoveryTestSupport() {}

    static GenericContainer<?> consul(java.nio.file.Path dataDir) {
        GenericContainer<?> container =
                new GenericContainer<>(DockerImageName.parse("hashicorp/consul:1.22.7"))
                        .withExposedPorts(8500)
                        .withCommand(
                                "agent",
                                "-server",
                                "-bootstrap-expect=1",
                                "-client=0.0.0.0",
                                "-bind=0.0.0.0",
                                "-data-dir=/consul/data")
                        .waitingFor(
                                Wait.forHttp("/v1/status/leader").forPort(8500).forStatusCode(200));
        if (dataDir != null) {
            container.withFileSystemBind(dataDir.toString(), "/consul/data");
        }
        return container;
    }

    static GenericContainer<?> consul() {
        return consul(null);
    }

    static void waitForLeader(GenericContainer<?> consul) {
        waitUntil(
                () -> !get(consul, "/v1/status/leader").replace("\"", "").isBlank(),
                Duration.ofSeconds(30),
                "Consul sin líder");
    }

    static void waitForService(GenericContainer<?> consul, String service) {
        waitUntil(
                () -> !catalog(consul, service).isEmpty(),
                Duration.ofSeconds(30),
                "Servicio " + service + " no registrado");
    }

    static void waitForNoService(GenericContainer<?> consul, String service) {
        waitUntil(
                () -> catalog(consul, service).isEmpty(),
                Duration.ofSeconds(30),
                "Servicio " + service + " todavía registrado");
    }

    static JsonNode catalog(GenericContainer<?> consul, String service) {
        try {
            return JSON.readTree(get(consul, "/v1/catalog/service/" + service));
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static JsonNode health(GenericContainer<?> consul, String service) {
        try {
            return JSON.readTree(get(consul, "/v1/health/service/" + service + "?passing=1"));
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static String get(GenericContainer<?> consul, String path) {
        try {
            HttpResponse<String> response =
                    HTTP.send(
                            HttpRequest.newBuilder(
                                            URI.create(
                                                    "http://127.0.0.1:"
                                                            + consul.getMappedPort(8500)
                                                            + path))
                                    .timeout(Duration.ofSeconds(5))
                                    .GET()
                                    .build(),
                            HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new IllegalStateException("Consul respondió " + response.statusCode());
            }
            return response.body();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("No se pudo consultar Consul", ex);
        } catch (IOException ex) {
            throw new IllegalStateException("No se pudo consultar Consul", ex);
        }
    }

    static ConfigurableApplicationContext startProvider(GenericContainer<?> consul, int port) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.application.name", PROVIDER);
        properties.put("server.port", port);
        properties.put("spring.main.banner-mode", "off");
        properties.put(
                "spring.autoconfigure.exclude",
                "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration,org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration,org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration,org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration,org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration");
        properties.put("spring.cloud.consul.host", "127.0.0.1");
        properties.put("spring.cloud.consul.port", consul.getMappedPort(8500));
        properties.put("spring.cloud.consul.discovery.enabled", "true");
        properties.put("spring.cloud.consul.service-registry.enabled", "true");
        properties.put("spring.cloud.consul.discovery.fail-fast", "false");
        properties.put("spring.cloud.consul.discovery.register-health-check", "false");
        properties.put("spring.cloud.consul.discovery.prefer-ip-address", "true");
        properties.put("spring.cloud.consul.discovery.ip-address", "127.0.0.1");
        properties.put("spring.cloud.consul.discovery.port", port);
        properties.put("spring.cloud.consul.discovery.instance-id", "provider-test");
        properties.put("spring.cloud.consul.discovery.catalog-services-watch.enabled", "false");
        return new SpringApplicationBuilder(ProviderApp.class)
                .web(WebApplicationType.SERVLET)
                .properties(properties)
                .run();
    }

    static ConfigurableApplicationContext startConsumer(int consulPort, int providerPort) {
        Map<String, Object> properties = new HashMap<>();
        properties.put("spring.application.name", "consumer-test");
        properties.put("spring.main.banner-mode", "off");
        properties.put(
                "spring.autoconfigure.exclude",
                "org.springframework.boot.security.autoconfigure.SecurityAutoConfiguration,org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration,org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration,org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterAutoConfiguration,org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration");
        properties.put("spring.main.web-application-type", "none");
        properties.put("spring.cloud.consul.host", "127.0.0.1");
        properties.put("spring.cloud.consul.port", consulPort);
        properties.put("spring.cloud.consul.discovery.enabled", "true");
        properties.put("spring.cloud.consul.service-registry.enabled", "false");
        properties.put("spring.cloud.consul.discovery.fail-fast", "false");
        properties.put("spring.cloud.consul.discovery.catalog-services-watch.enabled", "false");
        properties.put("spring.cloud.discovery.client.simple.order", "100");
        properties.put(
                "spring.cloud.discovery.client.simple.instances." + PROVIDER + "[0].uri",
                "http://127.0.0.1:" + providerPort);
        properties.put("spring.cloud.loadbalancer.cache.enabled", "false");
        return new SpringApplicationBuilder(ConsumerApp.class).properties(properties).run();
    }

    static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException ex) {
            throw new IllegalStateException("No hay puerto libre", ex);
        }
    }

    static void waitUntil(BooleanSupplier condition, Duration timeout, String message) {
        Instant deadline = Instant.now().plus(timeout);
        while (Instant.now().isBefore(deadline)) {
            if (condition.getAsBoolean()) {
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                fail(message, ex);
            }
        }
        fail(message);
    }

    record SimpleServer(HttpServer server, int port) implements AutoCloseable {

        static SimpleServer start(String body) {
            try {
                HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
                server.createContext(
                        "/hello",
                        exchange -> {
                            byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                            exchange.getResponseHeaders().add("Content-Type", "text/plain");
                            exchange.sendResponseHeaders(200, bytes.length);
                            exchange.getResponseBody().write(bytes);
                            exchange.close();
                        });
                server.start();
                return new SimpleServer(server, server.getAddress().getPort());
            } catch (IOException ex) {
                throw new IllegalStateException(ex);
            }
        }

        @Override
        public void close() {
            server.stop(0);
        }
    }
}
