package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.prioridadSubatendidos;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.CandidatoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.RankingFactory;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacion;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

public class AlgoritmoPrioridadSubatendidos implements AlgoritmoAsignacion {

    private final double factorSuavizado;
    private final RankingFactory rankingFactory;

    public AlgoritmoPrioridadSubatendidos(double factorSuavizado) {
        this(factorSuavizado, new RankingFactory());
    }

    public AlgoritmoPrioridadSubatendidos(double factorSuavizado, RankingFactory rankingFactory) {
        this.factorSuavizado = factorSuavizado;
        this.rankingFactory = rankingFactory;
    }

    public double getFactorSuavizado() {
        return factorSuavizado;
    }

    @Override
    public Ranking rankear(DonacionSegmentada donacion, List<CandidatoMatchmaking> candidatos) {
        LocalDate inicioTrimestre = LocalDate.now().minusMonths(3);

        Map<CandidatoMatchmaking, Double> puntajes =
                candidatos.stream()
                        .collect(
                                Collectors.toMap(
                                        c -> c,
                                        c ->
                                                calcularPuntaje(
                                                        c.getEntidadBeneficiaria(),
                                                        inicioTrimestre)));

        return rankingFactory.generarRanking(nombre(), puntajes);
    }

    private double calcularPuntaje(EntidadBeneficiaria entidad, LocalDate desde) {
        double donacionesRecibidas =
                entidad.getNecesidades().stream()
                        .mapToDouble(n -> n.contarDonacionesDesde(desde))
                        .sum();
        return 1.0 / (1.0 + donacionesRecibidas * factorSuavizado);
    }

    @Override
    public String nombre() {
        return "Prioridad Subatendidos";
    }
}
