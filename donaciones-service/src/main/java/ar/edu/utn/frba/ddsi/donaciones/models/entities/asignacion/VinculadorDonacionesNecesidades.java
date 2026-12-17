package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.exceptions.domain.api.BusinessRuleException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.EntidadBeneficiaria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacion;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class VinculadorDonacionesNecesidades {

    private final List<AlgoritmoAsignacion> algoritmos;

    public VinculadorDonacionesNecesidades(List<AlgoritmoAsignacion> algoritmos) {
        if (algoritmos == null || algoritmos.isEmpty()) {
            throw new BusinessRuleException("Debe haber al menos un algoritmo");
        }

        this.algoritmos = new ArrayList<>();

        algoritmos.forEach(this::agregarAlgoritmo);
    }

    public void agregarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        this.validarAlgoritmo(algoritmo);
        algoritmos.add(algoritmo);
    }

    private void validarAlgoritmo(AlgoritmoAsignacion algoritmo) {
        if (algoritmo == null) {
            throw new BusinessRuleException("El algoritmo no puede ser null");
        }

        boolean algoritmoYaExiste =
                this.algoritmos.stream().anyMatch(a -> a.getClass().equals(algoritmo.getClass()));

        if (algoritmoYaExiste) {
            throw new BusinessRuleException("Ya existe ese algoritmo");
        }
    }

    public PropuestaMatchmaking aplicarAlgoritmos(
            DonacionSegmentada donacionSegmentada,
            List<EntidadBeneficiaria> entidadesBeneficiarias) {

        List<CandidatoMatchmaking> candidatos =
                entidadesBeneficiarias.stream()
                        .flatMap(
                                e ->
                                        e.getNecesidades().stream()
                                                .filter(n -> n.admiteNuevasAsignaciones())
                                                .filter(
                                                        n ->
                                                                n.esDeSubcategoria(
                                                                        donacionSegmentada
                                                                                .getSubCategoria()))
                                                .map(n -> new CandidatoMatchmaking(n, e)))
                        .toList();

        List<Ranking> rankings =
                algoritmos.stream().map(a -> a.rankear(donacionSegmentada, candidatos)).toList();

        List<Coincidencia> coincidencias = obtenerInterseccion(rankings);

        return new PropuestaMatchmaking(donacionSegmentada, coincidencias, rankings);
    }

    private List<Coincidencia> obtenerInterseccion(List<Ranking> rankings) {

        List<CandidatoMatchmaking> candidatosEnComun =
                rankings.getFirst().getEntradas().stream()
                        .map(
                                e ->
                                        new CandidatoMatchmaking(
                                                e.getNecesidad(), e.getEntidadBeneficiaria()))
                        .collect(Collectors.toList());

        rankings.stream()
                .skip(1)
                .map(
                        r ->
                                r.getEntradas().stream()
                                        .map(
                                                e ->
                                                        new CandidatoMatchmaking(
                                                                e.getNecesidad(),
                                                                e.getEntidadBeneficiaria()))
                                        .toList())
                .forEach(candidatosEnComun::retainAll);

        return candidatosEnComun.stream()
                .map(c -> new Coincidencia(null, c, sumarPuntajes(c, rankings)))
                .toList();
    }

    private double sumarPuntajes(CandidatoMatchmaking candidato, List<Ranking> rankings) {

        return rankings.stream()
                .flatMap(r -> r.getEntradas().stream())
                .filter(
                        e ->
                                e.getEntidadBeneficiaria()
                                                .equals(candidato.getEntidadBeneficiaria())
                                        && e.getNecesidad().equals(candidato.getNecesidad()))
                .mapToDouble(ElementoRanking::getPuntaje)
                .sum();
    }
}
