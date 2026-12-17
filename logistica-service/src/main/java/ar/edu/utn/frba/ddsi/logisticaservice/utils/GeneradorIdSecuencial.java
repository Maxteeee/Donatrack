package ar.edu.utn.frba.ddsi.logisticaservice.utils;

public class GeneradorIdSecuencial {
    private Long ultimoId = 0L;

    public synchronized Long generar() {
        ultimoId++;
        return ultimoId;
    }
}
