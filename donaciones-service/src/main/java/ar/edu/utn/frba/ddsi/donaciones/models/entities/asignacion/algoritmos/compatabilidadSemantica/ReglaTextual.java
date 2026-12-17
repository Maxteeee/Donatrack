package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.compatabilidadSemantica;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.DonacionSegmentada;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.Necesidad;
import org.apache.commons.text.similarity.LevenshteinDistance;

public class ReglaTextual implements ReglaCompatibilidad {

    @Override
    public double calcular(DonacionSegmentada donacion, Necesidad necesidad) {
        String descripcion = necesidad.getDescripcion();

        return donacion.getBienes().stream()
                .mapToDouble(bien -> similitudLevenshtein(bien.getNombre(), descripcion))
                .average()
                .orElse(0.0);
    }

    private double similitudLevenshtein(String nombre, String descripcion) {
        int distancia =
                LevenshteinDistance.getDefaultInstance()
                        .apply(nombre.toLowerCase(), descripcion.toLowerCase());
        int maxLen = Math.max(nombre.length(), descripcion.length());
        if (maxLen == 0) return 1.0;
        return 1.0 - ((double) distancia / maxLen);
    }
}
