package ar.edu.utn.frba.ddsi.frontend.services;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.frontend.config.MinioConfig;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.mock.web.MockMultipartFile;

/** Prueba optativa: requiere Docker y recrea únicamente el contenedor MinIO de este proyecto. */
@EnabledIfSystemProperty(named = "minio.integration", matches = "true")
class MinioIntegrationTest {
    @Test
    void conservaLosObjetosAlRecrearElContenedorYElBucketEsPrivado() throws Exception {
        String endpoint = System.getenv().getOrDefault("MINIO_ENDPOINT", "http://localhost:9000");
        var cliente =
                new MinioConfig()
                        .minioClient(
                                endpoint,
                                System.getenv().getOrDefault("MINIO_ACCESS_KEY", "donatrack-local"),
                                System.getenv()
                                        .getOrDefault(
                                                "MINIO_SECRET_KEY", "donatrack-local-secret"));
        var imagenes =
                new AlmacenImagenes(
                        cliente,
                        System.getenv().getOrDefault("MINIO_BUCKET", "donatrack-imagenes"));
        byte[] jpg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 1, 2, 3};
        List<String> referencias = new ArrayList<>();
        try {
            referencias.addAll(
                    imagenes.guardar(
                            "bienes",
                            List.of(new MockMultipartFile("foto", "bien.jpg", "image/jpeg", jpg)),
                            1));
            referencias.addAll(
                    imagenes.guardar(
                            "entregas",
                            List.of(
                                    new MockMultipartFile(
                                            "foto", "entrega.jpg", "image/jpeg", jpg)),
                            5));
            comprobarContenido(imagenes, referencias, jpg);
            var anonimo = java.net.http.HttpClient.newHttpClient();
            var pedido =
                    java.net.http.HttpRequest.newBuilder(
                                    java.net.URI.create(
                                            endpoint
                                                    + "/"
                                                    + System.getenv()
                                                            .getOrDefault(
                                                                    "MINIO_BUCKET",
                                                                    "donatrack-imagenes")
                                                    + "/"
                                                    + referencias
                                                            .getFirst()
                                                            .substring("/imagenes/".length())))
                            .GET()
                            .build();
            assertEquals(
                    403,
                    anonimo.send(pedido, java.net.http.HttpResponse.BodyHandlers.discarding())
                            .statusCode());

            Path raiz = Path.of("").toAbsolutePath();
            if (!Files.exists(raiz.resolve("docker-compose.yml"))) raiz = raiz.getParent();
            var proceso =
                    new ProcessBuilder(
                                    "docker",
                                    "compose",
                                    "-f",
                                    raiz.resolve("docker-compose.yml").toString(),
                                    "up",
                                    "-d",
                                    "--no-deps",
                                    "--force-recreate",
                                    "--wait",
                                    "--wait-timeout",
                                    "45",
                                    "minio")
                            .inheritIO()
                            .start();
            assertTrue(proceso.waitFor(60, TimeUnit.SECONDS), "Docker no terminó a tiempo");
            assertEquals(0, proceso.exitValue());
            comprobarContenido(imagenes, referencias, jpg);
        } finally {
            imagenes.descartar(referencias);
            cliente.close();
        }
    }

    private void comprobarContenido(
            AlmacenImagenes imagenes, List<String> referencias, byte[] esperado) throws Exception {
        for (String referencia : referencias) {
            String[] partes = referencia.substring("/imagenes/".length()).split("/");
            try (var contenido = imagenes.abrir(partes[0], partes[1])) {
                assertArrayEquals(esperado, contenido.readAllBytes());
            }
        }
    }
}
