package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.common.importaciones.Lotes;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.importaciones.ImportacionFila;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ImportacionesLoteClient {
    private final RestClient client;
    private final String auth, notificaciones, incentivos, password;

    public ImportacionesLoteClient(
            RestClient.Builder builder,
            @Value("${autenticacion.base-url}") String auth,
            @Value("${notificaciones.base-url}") String notificaciones,
            @Value("${incentivos.base-url}") String incentivos,
            @Value("${app.auth.internal-token}") String token,
            @Value("${app.usuarios.password-inicial}") String password,
            @Value("${app.importaciones.http-timeout-segundos:120}") long timeout) {
        var factory =
                new JdkClientHttpRequestFactory(
                        HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(timeout));
        client = builder.requestFactory(factory).defaultHeader("X-Internal-Token", token).build();
        this.auth = auth;
        this.notificaciones = notificaciones;
        this.incentivos = incentivos;
        this.password = password;
    }

    public List<Lotes.Resultado> ejecutar(String etapa, List<ImportacionFila> filas) {
        String url;
        Object cuerpo;
        HttpMethod metodo = HttpMethod.POST;
        switch (etapa) {
            case "CREAR_CUENTA" -> {
                url = auth + "/auth/users/lote";
                cuerpo =
                        filas.stream()
                                .map(
                                        f ->
                                                new Lotes.Cuenta(
                                                        f.clave(),
                                                        f.getEmail(),
                                                        password,
                                                        f.getRol()))
                                .toList();
            }
            case "SINCRONIZAR_CONTACTO" -> {
                url = notificaciones + "/contactos/lote";
                cuerpo =
                        filas.stream()
                                .map(
                                        f ->
                                                new Lotes.Contacto(
                                                        f.clave(),
                                                        f.getDonanteId(),
                                                        f.getNombre(),
                                                        f.getEmail()))
                                .toList();
            }
            case "CREAR_PERFIL" -> {
                url = incentivos + "/perfiles/lote";
                cuerpo =
                        filas.stream()
                                .map(
                                        f ->
                                                new Lotes.Perfil(
                                                        f.clave(), f.getDonanteId(), f.getNombre()))
                                .toList();
            }
            case "ACTIVAR_CUENTA" -> {
                url = auth + "/auth/users/lote/activar";
                cuerpo =
                        filas.stream()
                                .map(f -> new Lotes.Activacion(f.clave(), f.getUsuarioAuthId()))
                                .toList();
                metodo = HttpMethod.PATCH;
            }
            default -> throw new IllegalArgumentException("Etapa desconocida");
        }
        List<Lotes.Resultado> resultado =
                client.method(metodo)
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(cuerpo)
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<Lotes.Resultado>>() {});
        return resultado == null ? List.of() : resultado;
    }
}
