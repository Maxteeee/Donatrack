package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.donaciones.dto.Client.CrearUsuarioRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.UsuarioCreadoResponseDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.AutenticacionPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class AutenticacionRestAdapter implements AutenticacionPort {

    private static final String HEADER_TOKEN_INTERNO = "X-Internal-Token";

    private final RestTemplate restTemplate;

    @Value("${autenticacion.base-url}")
    private String baseUrl;

    @Value("${app.auth.internal-token}")
    private String internalToken;

    public AutenticacionRestAdapter(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Override
    public Long crearUsuario(String email, String contrasena, String rol) {
        UsuarioCreadoResponseDTO respuesta =
                restTemplate.postForObject(
                        baseUrl + "/auth/registro",
                        new CrearUsuarioRequestDTO(email, contrasena, rol),
                        UsuarioCreadoResponseDTO.class);
        return respuesta.usuarioAuthId();
    }

    @Override
    public void activarUsuario(Long usuarioAuthId) {
        if (usuarioAuthId == null) {
            return;
        }

        restTemplate.exchange(
                baseUrl + "/auth/users/" + usuarioAuthId + "/activar",
                HttpMethod.PATCH,
                new HttpEntity<>(null, headers()),
                Void.class);
    }

    @Override
    public void eliminarUsuario(Long usuarioAuthId) {
        if (usuarioAuthId == null) {
            return;
        }

        restTemplate.exchange(
                baseUrl + "/auth/users/" + usuarioAuthId,
                HttpMethod.DELETE,
                new HttpEntity<>(null, headers()),
                Void.class);
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(HEADER_TOKEN_INTERNO, internalToken);
        return headers;
    }
}
