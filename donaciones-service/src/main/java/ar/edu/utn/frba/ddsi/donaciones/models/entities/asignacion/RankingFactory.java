package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

public class RankingFactory {

    public static final int DEFAULT_MAX_ENTIDADES = 10;

    private final int maxEntidades;

    public RankingFactory() {
        this(DEFAULT_MAX_ENTIDADES);
    }

    public RankingFactory(int maxEntidades) {
        if (maxEntidades < 1)
            throw new IllegalArgumentException("El maximo de entidades debe ser mayor a 0");
        this.maxEntidades = maxEntidades;
    }

    public int getMaxEntidades() {
        return maxEntidades;
    }

    public Ranking generarRanking(String algoritmo, Map<CandidatoMatchmaking, Double> puntajes) {
        List<Map.Entry<CandidatoMatchmaking, Double>> elegidos = elegirCandidatos(puntajes);
        return new Ranking(algoritmo, elementosRanking(elegidos));
    }

    private List<Map.Entry<CandidatoMatchmaking, Double>> elegirCandidatos(
            Map<CandidatoMatchmaking, Double> puntajes) {
        return puntajes.entrySet().stream()
                .filter(e -> e.getValue() > 0)
                .sorted(Map.Entry.<CandidatoMatchmaking, Double>comparingByValue().reversed())
                .limit(maxEntidades)
                .toList();
    }

    private List<ElementoRanking> elementosRanking(
            List<Map.Entry<CandidatoMatchmaking, Double>> candidatos) {
        return IntStream.range(0, candidatos.size())
                .mapToObj(
                        i ->
                                new ElementoRanking(
                                        candidatos.get(i).getKey(),
                                        i + 1,
                                        candidatos.get(i).getValue()))
                .toList();
    }
}
