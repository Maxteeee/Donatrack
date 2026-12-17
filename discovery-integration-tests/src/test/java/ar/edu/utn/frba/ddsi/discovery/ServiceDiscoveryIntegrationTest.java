package ar.edu.utn.frba.ddsi.discovery;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.GenericContainer;

class ServiceDiscoveryIntegrationTest {

    @Test
    void registraServicioConIpYPuerto() {
        GenericContainer<?> consul = DiscoveryTestSupport.consul();
        ConfigurableApplicationContext provider = null;
        try {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            int port = DiscoveryTestSupport.freePort();
            provider = DiscoveryTestSupport.startProvider(consul, port);
            DiscoveryTestSupport.waitForService(consul, DiscoveryTestSupport.PROVIDER);

            JsonNode service =
                    DiscoveryTestSupport.catalog(consul, DiscoveryTestSupport.PROVIDER).get(0);
            assertThat(service.get("ServiceAddress").asText()).isEqualTo("127.0.0.1");
            assertThat(service.get("ServicePort").asInt()).isEqualTo(port);
            assertThat(DiscoveryTestSupport.health(consul, DiscoveryTestSupport.PROVIDER))
                    .isNotEmpty();
        } finally {
            close(provider);
            consul.stop();
        }
    }

    @Test
    void usaFallbackSimpleSiConsulNoTieneInstancias() {
        GenericContainer<?> consul = DiscoveryTestSupport.consul();
        ConfigurableApplicationContext consumer = null;
        try (DiscoveryTestSupport.SimpleServer simple =
                DiscoveryTestSupport.SimpleServer.start("fallback")) {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            consumer =
                    DiscoveryTestSupport.startConsumer(consul.getMappedPort(8500), simple.port());
            assertThat(call(consumer)).isEqualTo("fallback");
        } finally {
            close(consumer);
            consul.stop();
        }
    }

    @Test
    void desregistraAlCerrarGracefully() {
        GenericContainer<?> consul = DiscoveryTestSupport.consul();
        ConfigurableApplicationContext provider = null;
        try {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            provider = DiscoveryTestSupport.startProvider(consul, DiscoveryTestSupport.freePort());
            DiscoveryTestSupport.waitForService(consul, DiscoveryTestSupport.PROVIDER);

            provider.close();
            provider = null;
            DiscoveryTestSupport.waitForNoService(consul, DiscoveryTestSupport.PROVIDER);
        } finally {
            close(provider);
            consul.stop();
        }
    }

    @Test
    void usaFallbackSiConsulSeCaeDespuesDelRegistro() {
        GenericContainer<?> consul = DiscoveryTestSupport.consul();
        ConfigurableApplicationContext provider = null;
        ConfigurableApplicationContext consumer = null;
        try {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            int port = DiscoveryTestSupport.freePort();
            provider = DiscoveryTestSupport.startProvider(consul, port);
            DiscoveryTestSupport.waitForService(consul, DiscoveryTestSupport.PROVIDER);

            int consulPort = consul.getMappedPort(8500);
            consul.stop();
            consumer = DiscoveryTestSupport.startConsumer(consulPort, port);
            assertThat(call(consumer)).isEqualTo("provider");
        } finally {
            close(consumer);
            close(provider);
            if (consul.isRunning()) {
                consul.stop();
            }
        }
    }

    @Test
    void usaFallbackSiConsulEstaCaidoAlIniciarConsumidor() {
        GenericContainer<?> consul = DiscoveryTestSupport.consul();
        ConfigurableApplicationContext consumer = null;
        try (DiscoveryTestSupport.SimpleServer simple =
                DiscoveryTestSupport.SimpleServer.start("sin-consul")) {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            int consulPort = consul.getMappedPort(8500);
            consul.stop();

            consumer = DiscoveryTestSupport.startConsumer(consulPort, simple.port());
            assertThat(call(consumer)).isEqualTo("sin-consul");
        } finally {
            close(consumer);
            if (consul.isRunning()) {
                consul.stop();
            }
        }
    }

    @Test
    void conservaRegistroAlReiniciarConsulConVolumen() throws Exception {
        Path dataDir = java.nio.file.Files.createTempDirectory("consul-data");
        GenericContainer<?> consul = DiscoveryTestSupport.consul(dataDir);
        ConfigurableApplicationContext provider = null;
        ConfigurableApplicationContext consumer = null;
        try {
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            int port = DiscoveryTestSupport.freePort();
            provider = DiscoveryTestSupport.startProvider(consul, port);
            DiscoveryTestSupport.waitForService(consul, DiscoveryTestSupport.PROVIDER);

            consul.stop();
            consul = DiscoveryTestSupport.consul(dataDir);
            consul.start();
            DiscoveryTestSupport.waitForLeader(consul);
            DiscoveryTestSupport.waitForService(consul, DiscoveryTestSupport.PROVIDER);

            consumer = DiscoveryTestSupport.startConsumer(consul.getMappedPort(8500), port);
            assertThat(call(consumer)).isEqualTo("provider");
        } finally {
            close(consumer);
            close(provider);
            consul.stop();
            relaxPermissions(dataDir);
            try (var paths = java.nio.file.Files.walk(dataDir)) {
                paths.sorted(java.util.Comparator.reverseOrder())
                        .forEach(
                                p -> {
                                    try {
                                        java.nio.file.Files.deleteIfExists(p);
                                    } catch (Exception ignored) {
                                    }
                                });
            } catch (Exception ignored) {
            }
        }
    }

    private void relaxPermissions(Path dir) {
        try {
            new ProcessBuilder("chmod", "-R", "777", dir.toString()).start().waitFor();
        } catch (Exception ignored) {
        }
    }

    private String call(ConfigurableApplicationContext consumer) {
        return consumer.getBean(RestTemplate.class)
                .getForObject("http://" + DiscoveryTestSupport.PROVIDER + "/hello", String.class);
    }

    private void close(ConfigurableApplicationContext context) {
        if (context != null) {
            context.close();
        }
    }
}
