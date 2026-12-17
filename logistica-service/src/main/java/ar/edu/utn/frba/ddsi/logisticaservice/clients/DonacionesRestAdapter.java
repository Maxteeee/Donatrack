package ar.edu.utn.frba.ddsi.logisticaservice.clients;

import ar.edu.utn.frba.ddsi.common.security.InternalTokenOrAdminAuthorizationManager;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.ActualizarEstadoDonacionRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.ActualizarEstadosDonacionesEnMasaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.request.NotificacionEntregaRequestDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.dto.response.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logisticaservice.services.ports.DonacionesPort;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@Slf4j
public class DonacionesRestAdapter implements DonacionesPort {

    private final RestClient restClient;

    @Value("${donaciones.base-url}")
    private String baseUrl;

    public DonacionesRestAdapter(
            RestClient.Builder builder, @Value("${app.auth.internal-token}") String internalToken) {
        // CSC exige el token interno en las rutas de servicio a servicio (notificaciones de
        // entrega).
        this.restClient =
                builder.defaultHeader(
                                InternalTokenOrAdminAuthorizationManager.HEADER, internalToken)
                        .build();
    }

    @Override
    public List<DonacionAsignadaDTO> obtenerDonacionesAsignadas() {
        String url = baseUrl + "/donaciones-segmentadas?estado=Asignada";
        return restClient
                .get()
                .uri(url)
                .retrieve()
                .body(new ParameterizedTypeReference<List<DonacionAsignadaDTO>>() {});
    }

    @Override
    public void cambiarEstado(Long id, ActualizarEstadoDonacionRequestDTO request) {
        String url = baseUrl + "/donaciones-segmentadas/" + id + "/estado";
        ActualizarEstadoDonacionRequestDTO req =
                new ActualizarEstadoDonacionRequestDTO(
                        request.evento(),
                        request.motivo(),
                        request.necesidadId(),
                        request.entidadId());
        restClient.patch().uri(url).body(req).retrieve().toBodilessEntity();
    }

    @Override
    public void cambiarEstadoEnMasa(
            List<Long> donaciones, String evento, String motivo, Long necesidadId, Long entidadId) {
        String url = baseUrl + "/donaciones-segmentadas/volumen-estado";

        ActualizarEstadosDonacionesEnMasaRequestDTO data =
                new ActualizarEstadosDonacionesEnMasaRequestDTO(
                        donaciones, evento, motivo, necesidadId, entidadId);
        restClient.patch().uri(url).body(data).retrieve().toBodilessEntity();
    }

    @Override
    public void enviarNotificacionDeEntrega(NotificacionEntregaRequestDTO request) {
        restClient
                .post()
                .uri(baseUrl + "/notificaciones-logistica")
                .body(request)
                .retrieve()
                .toBodilessEntity();
        log.debug("Aviso de entrega comunicado a Donaciones");
    }
}
