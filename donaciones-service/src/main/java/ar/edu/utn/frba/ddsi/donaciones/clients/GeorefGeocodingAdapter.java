package ar.edu.utn.frba.ddsi.donaciones.clients;

import ar.edu.utn.frba.ddsi.donaciones.dto.Compartidas.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.DireccionNoEncontradaException;
import ar.edu.utn.frba.ddsi.donaciones.services.ports.GeocodingPort;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class GeorefGeocodingAdapter implements GeocodingPort {

    private static final String CABA = "Ciudad Autónoma de Buenos Aires";
    private static final Set<String> ALIAS_CABA =
            Set.of("caba", "capital federal", "ciudad autónoma de buenos aires");

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public GeorefGeocodingAdapter(
            @Qualifier("externalRestTemplate") RestTemplate restTemplate,
            @Value("${georef.base-url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    @Override
    public Coordenadas geocodificar(DireccionDTO direccion) {
        UriComponentsBuilder uri =
                UriComponentsBuilder.fromUriString(baseUrl + "/direcciones")
                        .queryParam(
                                "direccion",
                                direccion.calle().trim() + " " + direccion.altura().trim())
                        .queryParam("max", 1);

        if (ALIAS_CABA.contains(direccion.ciudad().trim().toLowerCase())) {
            uri.queryParam("provincia", CABA);
        } else {
            uri.queryParam("provincia", direccion.provincia())
                    .queryParam("localidad_censal", direccion.ciudad());
        }

        URI destino = uri.build().encode().toUri();
        RespuestaGeoref respuesta = restTemplate.getForObject(destino, RespuestaGeoref.class);

        Ubicacion ubicacion =
                (respuesta == null
                                || respuesta.direcciones() == null
                                || respuesta.direcciones().isEmpty())
                        ? null
                        : respuesta.direcciones().get(0).ubicacion();
        if (ubicacion == null || ubicacion.lat() == null || ubicacion.lon() == null) {
            throw new DireccionNoEncontradaException(
                    "No se pudo ubicar la dirección, verificá calle, altura, ciudad y provincia.");
        }
        return new Coordenadas(ubicacion.lat(), ubicacion.lon());
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record RespuestaGeoref(List<ResultadoGeoref> direcciones) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ResultadoGeoref(Ubicacion ubicacion) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Ubicacion(Double lat, Double lon) {}
}
