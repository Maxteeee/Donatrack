package ar.edu.utn.frba.ddsi.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

class GatewayResolveTest {

    private static final HttpClient HTTP = HttpClient.newHttpClient();

    @Test
    void resuelveElNuevoContenedorSinReiniciarNginx() throws IOException {
        try (Network network = Network.newNetwork()) {
            GenericContainer<?> targetA = target(network, "gateway/index-a.html");
            GenericContainer<?> gateway = gateway(network);
            GenericContainer<?> targetB = target(network, "gateway/index-b.html");
            try {
                targetA.start();
                gateway.start();
                assertThat(get(gateway)).contains("A");

                targetA.stop();
                targetB.start();
                DiscoveryTestSupport.waitUntil(
                        () -> get(gateway).contains("B"),
                        Duration.ofSeconds(20),
                        "nginx no resolvió el contenedor nuevo");
            } finally {
                targetB.stop();
                gateway.stop();
                targetA.stop();
            }
        }
    }

    private GenericContainer<?> target(Network network, String resource) {
        return new GenericContainer<>(DockerImageName.parse("nginx:1.31.8-alpine"))
                .withNetwork(network)
                .withNetworkAliases("target")
                .withCopyFileToContainer(
                        MountableFile.forClasspathResource(resource),
                        "/usr/share/nginx/html/index.html");
    }

    private GenericContainer<?> gateway(Network network) {
        return new GenericContainer<>(DockerImageName.parse("nginx:1.31.8-alpine"))
                .withNetwork(network)
                .withNetworkAliases("gateway")
                .withExposedPorts(8080)
                .withCopyFileToContainer(
                        MountableFile.forClasspathResource("gateway/nginx.conf"),
                        "/etc/nginx/nginx.conf")
                .waitingFor(Wait.forListeningPort());
    }

    private String get(GenericContainer<?> gateway) {
        try {
            return HTTP.send(
                            HttpRequest.newBuilder(
                                            URI.create(
                                                    "http://127.0.0.1:"
                                                            + gateway.getMappedPort(8080)
                                                            + "/"))
                                    .timeout(Duration.ofSeconds(5))
                                    .GET()
                                    .build(),
                            HttpResponse.BodyHandlers.ofString())
                    .body();
        } catch (IOException | InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(ex);
        }
    }
}
