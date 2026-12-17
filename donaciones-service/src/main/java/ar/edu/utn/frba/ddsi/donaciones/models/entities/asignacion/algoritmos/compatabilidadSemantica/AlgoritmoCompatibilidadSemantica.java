package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.CandidatoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.RankingFactory;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacion;
import java.util.*;
import java.util.stream.Collectors;

public class AlgoritmoCompatibilidadSemantica implements AlgoritmoAsignacion {

    private final RankingFactory rankingFactory;
    private final List<PesoRegla> reglas;

    public AlgoritmoCompatibilidadSemantica(List<PesoRegla> reglas) {
        this(reglas, new RankingFactory());
    }

    public AlgoritmoCompatibilidadSemantica(List<PesoRegla> reglas, RankingFactory rankingFactory) {
        double sumaPesos = reglas.stream().mapToDouble(PesoRegla::peso).sum();
        if (Math.abs(sumaPesos - 1.0) > 0.001) {
            throw new BusinessRuleException("La suma de los pesos debe ser 1");
        }
        this.reglas = new ArrayList<>(reglas);
        this.rankingFactory = rankingFactory;
    }

    public void agregarRegla(PesoRegla nuevaRegla) {
        reglas.add(nuevaRegla);
    }

    @Override
    public Ranking rankear(DonacionSegmentada donacion, List<CandidatoMatchmaking> candidatos) {

        Map<CandidatoMatchmaking, Double> puntajes =
                candidatos.stream()
                        .collect(
                                Collectors.toMap(
                                        c -> c, c -> calcularPuntaje(donacion, c.getNecesidad())));

        return rankingFactory.generarRanking(nombre(), puntajes);
    }

    private double calcularPuntaje(DonacionSegmentada donacion, Necesidad necesidad) {

        PesoRegla regla_1 = reglas.getFirst();
        PesoRegla regla_2 = reglas.get(1);
        PesoRegla regla_3 = reglas.get(2);

        double resultado_regla_1 =
                regla_1.peso()
                        * Math.pow(
                                regla_1.regla().calcular(donacion, necesidad), 2); // elevado a la 2
        double resultado_regla_2 = regla_2.peso() * regla_2.regla().calcular(donacion, necesidad);
        double resultado_regla_3 = regla_3.peso() * regla_3.regla().calcular(donacion, necesidad);

        return resultado_regla_1 + resultado_regla_2 + resultado_regla_3;
    }

    public String nombre() {
        return "Compatibilidad Semantica";
    }
}
