package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.RankingFactory;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.VinculadorDonacionesNecesidades;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoAsignacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.PesoRegla;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.ReglaCoberturaVolumen;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.ReglaTextual;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica.ReglaTipoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.prioridadSubatendidos.AlgoritmoPrioridadSubatendidos;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class VinculadorFactory {

    private final AsignacionConfigService configService;

    public VinculadorFactory(AsignacionConfigService configService) {
        this.configService = configService;
    }

    public VinculadorDonacionesNecesidades crear() {
        double pesoTextual = configService.getDouble(AsignacionConfigService.PESO_TEXTUAL);
        double pesoVolumen = configService.getDouble(AsignacionConfigService.PESO_VOLUMEN);
        double pesoTipo = configService.getDouble(AsignacionConfigService.PESO_TIPO);
        double factorSuavizado = configService.getDouble(AsignacionConfigService.FACTOR_SUAVIZADO);
        int maxEntidades = configService.getInt(AsignacionConfigService.MAX_ENTIDADES);
        double puntajeExtraordinaria =
                configService.getDouble(AsignacionConfigService.PUNTAJE_EXTRAORDINARIA);
        double puntajeRecurrente =
                configService.getDouble(AsignacionConfigService.PUNTAJE_RECURRENTE);

        RankingFactory rankingFactory = new RankingFactory(maxEntidades);

        List<AlgoritmoAsignacion> algoritmos =
                List.of(
                        new AlgoritmoCompatibilidadSemantica(
                                List.of(
                                        new PesoRegla(new ReglaTextual(), pesoTextual),
                                        new PesoRegla(new ReglaCoberturaVolumen(), pesoVolumen),
                                        new PesoRegla(
                                                new ReglaTipoNecesidad(
                                                        puntajeExtraordinaria, puntajeRecurrente),
                                                pesoTipo)),
                                rankingFactory),
                        new AlgoritmoPrioridadSubatendidos(factorSuavizado, rankingFactory));

        return new VinculadorDonacionesNecesidades(algoritmos);
    }
}
