package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.CamionFormDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.EntregaDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.SeguimientoBackendDTO;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Cliente de integración contra el servicio de logística del backend: camiones, seguimiento y las
 * entregas confirmadas que alimentan la landing pública.
 */
@Component
public class LogisticaRestClient {

    private final RestClient restClient;
    private final EntidadesBeneficiariasRestClient entidadesClient;

    @Autowired
    public LogisticaRestClient(
            @Qualifier("logisticaBackendRestClient") RestClient restClient,
            EntidadesBeneficiariasRestClient entidadesClient) {
        this.restClient = restClient;
        this.entidadesClient = entidadesClient;
    }

    LogisticaRestClient(
            RestClient.Builder builder,
            String logisticaUrl,
            EntidadesBeneficiariasRestClient entidadesClient) {
        this(builder.baseUrl(logisticaUrl).build(), entidadesClient);
    }

    /**
     * Entregas confirmadas con el nombre de la entidad resuelto contra donaciones (logística solo
     * guarda el id). Una entidad que no se pueda resolver se muestra con un texto de respaldo.
     */
    public List<EntregaDTO> obtenerEntregasEntregadas() {
        List<EntregaEntregadaRow> entregas =
                restClient
                        .get()
                        .uri("/entregas/entregadas")
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<EntregaEntregadaRow>>() {});
        if (entregas == null) {
            throw new RestClientException("Respuesta vacía del servicio de logística");
        }

        Map<Long, String> razonesSociales =
                entidadesClient.obtenerRazonesSociales(
                        entregas.stream()
                                .map(EntregaEntregadaRow::entidadId)
                                .filter(Objects::nonNull)
                                .toList());

        return entregas.stream().map(entrega -> aDTO(entrega, razonesSociales)).toList();
    }

    private EntregaDTO aDTO(EntregaEntregadaRow entrega, Map<Long, String> razonesSociales) {
        String entidad =
                entrega.entidadId() == null
                        ? "Sin asignar"
                        : razonesSociales.getOrDefault(
                                entrega.entidadId(), "Entidad #" + entrega.entidadId());
        return new EntregaDTO(
                String.valueOf(entrega.id()),
                entidad,
                entrega.direccion(),
                entrega.fotos() == null ? List.of() : entrega.fotos(),
                entrega.cantidadDonaciones() == null ? 0 : entrega.cantidadDonaciones(),
                entrega.latitud(),
                entrega.longitud(),
                entrega.entidadId(),
                entrega.donacionIds() == null ? List.of() : entrega.donacionIds());
    }

    public List<CamionDTO> obtenerCamiones() {
        return restClient
                .get()
                .uri("/camiones")
                .retrieve()
                .body(new ParameterizedTypeReference<List<CamionDTO>>() {});
    }

    public CamionDTO crearCamion(CamionFormDTO form) {
        return restClient.post().uri("/camiones").body(form).retrieve().body(CamionDTO.class);
    }

    public CamionDTO obtenerCamion(String id) {
        return restClient.get().uri("/camiones/{id}", id).retrieve().body(CamionDTO.class);
    }

    public CamionDTO obtenerCamionDeChofer(Long choferId) {
        return restClient
                .get()
                .uri("/camiones/chofer/{choferId}", choferId)
                .retrieve()
                .body(CamionDTO.class);
    }

    public CamionDTO actualizarCamion(String id, CamionFormDTO form) {
        return restClient
                .put()
                .uri("/camiones/{id}", id)
                .body(form)
                .retrieve()
                .body(CamionDTO.class);
    }

    public void eliminarCamion(String id) {
        restClient.delete().uri("/camiones/{id}", id).retrieve().toBodilessEntity();
    }

    public void planificarDiaSiguiente() {
        restClient.post().uri("/rutas/planificar-dia-siguiente").retrieve().toBodilessEntity();
    }

    public void iniciarRuta(String id) {
        restClient.post().uri("/camiones/{id}/iniciar-ruta", id).retrieve().toBodilessEntity();
    }

    public void finalizarRuta(String id) {
        restClient.post().uri("/camiones/{id}/finalizar-ruta", id).retrieve().toBodilessEntity();
    }

    public void iniciarRutaDeChofer(Long choferId) {
        restClient
                .post()
                .uri("/camiones/chofer/{choferId}/iniciar-ruta", choferId)
                .retrieve()
                .toBodilessEntity();
    }

    public List<SeguimientoBackendDTO.Ubicacion> obtenerUbicaciones() {
        return restClient
                .get()
                .uri("/camiones/ubicaciones")
                .retrieve()
                .body(new ParameterizedTypeReference<List<SeguimientoBackendDTO.Ubicacion>>() {});
    }

    public Map<String, List<EntregaCamion>> obtenerEntregasPorCamion() {
        List<EntregaCamion> entregas =
                restClient
                        .get()
                        .uri("/entregas")
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<EntregaCamion>>() {});

        return entregas.stream()
                .filter(e -> e.camionId() != null)
                .collect(Collectors.groupingBy(EntregaCamion::camionId));
    }

    public record EntregaCamion(
            Long id,
            String camionId,
            String estado,
            EntidadEntrega entidad,
            List<DonacionEntrega> donaciones) {}

    public record EntidadEntrega(Long idExterno, DireccionEntrega direccion) {}

    public record DireccionEntrega(Double latitud, Double longitud, String direccionTexto) {}

    public record DonacionEntrega(
            Long donacionId, Double cantidadTotalBienes, Double pesoKg, Double volumenM3) {}

    public record EntregaEntregadaRow(
            Long id,
            Long entidadId,
            String direccion,
            Double latitud,
            Double longitud,
            List<String> fotos,
            Integer cantidadDonaciones,
            List<Long> donacionIds) {}
}
