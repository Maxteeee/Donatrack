package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.common.observabilidad.ObservabilidadAlta;
import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.ConfirmarDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.CrearPerfilRequestDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.Client.DatosDonacionDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.IncentivosPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class IncentivosRestAdapter implements IncentivosPort {

    private final RestTemplate restTemplate;

    public IncentivosRestAdapter(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @Value("${incentivos.base-url}")
    private String baseUrl;

    @Value("${app.auth.internal-token}")
    private String internalToken;

    @Override
    public void notificarNuevoDonante(Long donante_id, String nombre) {
        ObservabilidadAlta.actual()
                .ejecutar(
                        "crear_incentivos",
                        "donante",
                        () -> {
                            CrearPerfilRequestDTO datos =
                                    new CrearPerfilRequestDTO(donante_id, nombre);
                            post(baseUrl + "/incentivos/perfil", datos);
                        });
    }

    @Override
    public void enviarNuevaDonacion(Long donante_id, DatosDonacionDTO datos) {
        post(baseUrl + "/incentivos/" + donante_id + "/donacion/registrar", datos);
    }

    @Override
    public void enviarDonacionExitosa(Long donante_id, ConfirmarDonacionDTO datos) {
        post(baseUrl + "/incentivos/" + donante_id + "/donacion/confirmar", datos);
    }

    private void post(String url, Object cuerpo) {
        restTemplate.exchange(
                url, HttpMethod.POST, new HttpEntity<>(cuerpo, headers()), Void.class);
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.set(InternalTokenOrAdminAuthorizationManager.HEADER, internalToken);
        return headers;
    }
}
