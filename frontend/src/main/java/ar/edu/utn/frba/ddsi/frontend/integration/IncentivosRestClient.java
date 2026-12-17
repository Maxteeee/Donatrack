package ar.edu.utn.frba.ddsi.frontend.integration;

import ar.edu.utn.frba.ddsi.frontend.models.dto.DonanteRankingDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.IncentivosResumenDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.InsigniaProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.dto.MisionProgresoDTO;
import ar.edu.utn.frba.ddsi.frontend.models.enums.EstadoMision;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.server.ResponseStatusException;

@Component
public class IncentivosRestClient {

    private final RestClient incentivosClient;

    @Autowired
    public IncentivosRestClient(
            @Qualifier("incentivosBackendRestClient") RestClient incentivosClient) {
        this.incentivosClient = incentivosClient;
    }

    IncentivosRestClient(RestClient.Builder builder, String incentivosUrl) {
        this(builder.baseUrl(incentivosUrl).build());
    }

    public IncentivosResumenDTO obtenerProgresoIncentivos(Long donanteId) {
        try {
            ResumenResponse respuesta =
                    incentivosClient
                            .get()
                            .uri("/incentivos/{donanteId}/resumen", donanteId)
                            .retrieve()
                            .onStatus(
                                    status -> status.value() == 404,
                                    (request, response) -> {
                                        throw new ResponseStatusException(
                                                HttpStatus.NOT_FOUND,
                                                "Perfil de incentivos no encontrado");
                                    })
                            .body(ResumenResponse.class);
            if (respuesta == null
                    || respuesta.misiones() == null
                    || respuesta.insignias() == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY, "Respuesta incompleta del servicio de incentivos");
            }
            return new IncentivosResumenDTO(
                    respuesta.categoria(),
                    respuesta.insigniasGanadas(),
                    respuesta.insigniasTotales(),
                    respuesta.misiones().stream()
                            .map(
                                    m ->
                                            new MisionProgresoDTO(
                                                    m.misionId(),
                                                    m.nombre(),
                                                    m.descripcion(),
                                                    m.insigniaRecompensa(),
                                                    m.cantidadActual(),
                                                    m.cantidadObjetivo(),
                                                    m.estado(),
                                                    m.futura()))
                            .toList(),
                    respuesta.insignias().stream()
                            .map(
                                    i ->
                                            new InsigniaProgresoDTO(
                                                    i.insigniaId(),
                                                    i.imagen(),
                                                    i.textoDescriptivo(),
                                                    i.ganada(),
                                                    i.fechaGanada()))
                            .toList());
        } catch (RestClientException ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY, "No se pudieron consultar los incentivos", ex);
        }
    }

    private record ResumenResponse(
            String categoria,
            int insigniasGanadas,
            int insigniasTotales,
            List<MisionResponse> misiones,
            List<InsigniaResponse> insignias) {}

    private record MisionResponse(
            Long misionId,
            String nombre,
            String descripcion,
            String insigniaRecompensa,
            int cantidadActual,
            int cantidadObjetivo,
            EstadoMision estado,
            boolean futura) {}

    private record InsigniaResponse(
            Long insigniaId,
            String imagen,
            String textoDescriptivo,
            boolean ganada,
            LocalDate fechaGanada) {}

    public List<DonanteRankingDTO> obtenerRankingMensual(YearMonth periodo) {
        List<PosicionRankingResponse> posiciones =
                periodo.equals(YearMonth.now())
                        ? incentivosClient
                                .get()
                                .uri("/api/ranking/actual")
                                .retrieve()
                                .body(
                                        new ParameterizedTypeReference<
                                                List<PosicionRankingResponse>>() {})
                        : incentivosClient
                                .get()
                                .uri("/api/ranking/periodos/{periodo}", periodo)
                                .retrieve()
                                .body(
                                        new ParameterizedTypeReference<
                                                List<PosicionRankingResponse>>() {});

        return posiciones.stream()
                .map(
                        p ->
                                new DonanteRankingDTO(
                                        p.posicion(),
                                        p.perfilId(),
                                        p.nombre(),
                                        p.cantidadMisionesCompletadas()))
                .toList();
    }

    public List<YearMonth> obtenerPeriodosDisponibles() { // mes actual + meses ya cerrados
        List<YearMonth> cerrados =
                incentivosClient
                        .get()
                        .uri("/api/ranking/periodos")
                        .retrieve()
                        .body(new ParameterizedTypeReference<List<YearMonth>>() {});

        return Stream.concat(Stream.of(YearMonth.now()), cerrados.stream())
                .distinct()
                .sorted(Comparator.reverseOrder())
                .toList();
    }

    private record PosicionRankingResponse(
            int posicion, Long perfilId, String nombre, int cantidadMisionesCompletadas) {}
}
