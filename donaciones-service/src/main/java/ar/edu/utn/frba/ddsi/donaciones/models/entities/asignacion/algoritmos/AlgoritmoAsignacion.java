package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.CandidatoMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import java.util.List;

public interface AlgoritmoAsignacion {
    Ranking rankear(DonacionSegmentada donacion, List<CandidatoMatchmaking> candidatos);

    String nombre();
}
